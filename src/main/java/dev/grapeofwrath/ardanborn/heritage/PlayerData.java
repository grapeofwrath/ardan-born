package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/// Each player's chosen heritage and the contents of their Baggins' Pocket, kept in `plugins/ArdanBorn/players.yml`.
///
/// Held in memory; every change is written out off the main thread, and once more when the plugin stops.
public final class PlayerData {
    private static final String FILE = "players.yml";

    private static final Map<UUID, EnumMap<Layer, String>> CHOICES = new HashMap<>();
    private static final Map<UUID, String> POCKETS = new HashMap<>();
    private static @Nullable JavaPlugin plugin;
    private static final Object WRITE_LOCK = new Object();
    /// The newest text waiting to be written. Taken under the lock, so an older text never lands after a newer one.
    private static final java.util.concurrent.atomic.AtomicReference<String> PENDING =
            new java.util.concurrent.atomic.AtomicReference<>();

    private PlayerData() {}

    public static void load(JavaPlugin owner) {
        plugin = owner;
        CHOICES.clear();
        POCKETS.clear();
        YamlConfiguration yaml = new YamlConfiguration();
        File file = file();
        if (file.exists()) {
            try {
                yaml.load(file);
            } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
                // Never let an unreadable file be overwritten with nothing: keep a copy to mend by hand.
                File kept = new File(file.getParentFile(), FILE + ".broken-" + System.currentTimeMillis());
                try {
                    Files.copy(file.toPath(), kept.toPath());
                } catch (IOException copy) {
                    owner.getLogger().severe("Could not keep a copy of " + FILE + ": " + copy.getMessage());
                }
                owner.getLogger().severe(FILE + " could not be read (" + e.getMessage().lines().findFirst().orElse("")
                        + "). A copy was kept as " + kept.getName() + "; every player chooses again until it is mended.");
            }
        }
        for (String key : yaml.getKeys(false)) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            ConfigurationSection section = yaml.getConfigurationSection(key);
            if (section == null) continue;
            EnumMap<Layer, String> chosen = new EnumMap<>(Layer.class);
            for (Layer layer : Layer.values()) {
                String heritage = section.getString(layer.id());
                if (heritage != null) chosen.put(layer, heritage);
            }
            if (!chosen.isEmpty()) CHOICES.put(id, chosen);
            String pocket = section.getString("pocket");
            if (pocket != null) POCKETS.put(id, pocket);
        }
    }

    /** The heritage a player chose for a layer, which may no longer exist, or null. */
    public static @Nullable String chosen(UUID player, Layer layer) {
        EnumMap<Layer, String> chosen = CHOICES.get(player);
        return chosen == null ? null : chosen.get(layer);
    }

    public static Map<Layer, String> choices(UUID player) {
        EnumMap<Layer, String> chosen = CHOICES.get(player);
        return chosen == null ? Map.of() : Map.copyOf(chosen);
    }

    /** Sets (or with null, clears) a player's choices, and saves. */
    public static void choose(UUID player, Map<Layer, @Nullable String> choices) {
        EnumMap<Layer, String> chosen = CHOICES.computeIfAbsent(player, _ -> new EnumMap<>(Layer.class));
        choices.forEach((layer, heritage) -> {
            if (heritage == null) chosen.remove(layer);
            else chosen.put(layer, heritage);
        });
        if (chosen.isEmpty()) CHOICES.remove(player);
        save();
    }

    /** How many players, other than `except`, have chosen this heritage. */
    public static int countOf(String heritage, @Nullable UUID except) {
        int count = 0;
        for (Map.Entry<UUID, EnumMap<Layer, String>> entry : CHOICES.entrySet()) {
            if (entry.getKey().equals(except)) continue;
            if (entry.getValue().containsValue(heritage)) count++;
        }
        return count;
    }

    public static ItemStack[] pocket(UUID player, int size) {
        String encoded = POCKETS.get(player);
        ItemStack[] items = new ItemStack[size];
        if (encoded == null) return items;
        ItemStack[] stored = ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(encoded));
        System.arraycopy(stored, 0, items, 0, Math.min(size, stored.length));
        return items;
    }

    public static void setPocket(UUID player, ItemStack[] items) {
        boolean empty = true;
        for (ItemStack item : items) {
            if (item != null && !item.isEmpty()) {
                empty = false;
                break;
            }
        }
        if (empty) POCKETS.remove(player);
        else POCKETS.put(player, Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(items)));
        save();
    }

    /** Writes the file off the main thread. */
    public static void save() {
        if (plugin == null) return;
        PENDING.set(snapshot());
        Bukkit.getScheduler().runTaskAsynchronously(plugin, PlayerData::writePending);
    }

    /** Writes the file now, on this thread: for shutdown. */
    public static void saveNow() {
        if (plugin == null) return;
        PENDING.set(snapshot());
        writePending();
    }

    private static void writePending() {
        synchronized (WRITE_LOCK) {
            String text = PENDING.getAndSet(null);
            if (text != null) write(text);
        }
    }

    private static String snapshot() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(java.util.List.of(
                "Each player's heritage (ancestry, class and size) and Baggins' Pocket, by UUID.",
                "Written by ArdanBorn. Edit only while the server is stopped."));
        CHOICES.forEach((id, chosen) -> chosen.forEach((layer, heritage) -> yaml.set(id + "." + layer.id(), heritage)));
        POCKETS.forEach((id, pocket) -> yaml.set(id + ".pocket", pocket));
        return yaml.saveToString();
    }

    /// Written to a temporary file first and then moved, so a crash can't leave half a file.
    private static void write(String text) {
        synchronized (WRITE_LOCK) {
            File target = file();
            File temp = new File(target.getParentFile(), FILE + ".tmp");
            try {
                Files.writeString(temp.toPath(), text, StandardCharsets.UTF_8);
                Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                if (plugin != null) plugin.getLogger().severe("Could not save " + FILE + ": " + e.getMessage());
            }
        }
    }

    private static File file() {
        if (plugin == null) throw new IllegalStateException("PlayerData not loaded");
        return new File(plugin.getDataFolder(), FILE);
    }
}
