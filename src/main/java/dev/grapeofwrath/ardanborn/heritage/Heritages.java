package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Logger;

/// The heritages of every layer, read from `plugins/ArdanBorn/heritages/*.yml`.
///
/// The files bundled in the jar are copied there. A file is updated with the jar's newer copy only while it is
/// as we last wrote it, so an owner's edits are never overwritten; the hash of each copy we wrote is kept in
/// `heritages/.bundled.yml`. A bundled file that was deleted comes back on the next start: to remove a heritage,
/// set `enabled: false` in its file. A heritage no longer bundled is removed with its file, unless the owner has
/// edited it.
public final class Heritages {
    private static final String DIR = "heritages/";
    private static final String HASHES = ".bundled.yml";

    private static final Map<String, Heritage> BY_ID = new LinkedHashMap<>();

    private Heritages() {}

    public static @Nullable Heritage byId(@Nullable String id) {
        return id == null ? null : BY_ID.get(id.toLowerCase(Locale.ROOT));
    }

    /** Every heritage of a layer that can be chosen, in its order. */
    public static List<Heritage> of(Layer layer) {
        List<Heritage> list = new ArrayList<>();
        for (Heritage heritage : BY_ID.values()) {
            if (heritage.layer() == layer && heritage.enabled()) list.add(heritage);
        }
        list.sort(Comparator.comparingInt(Heritage::order).thenComparing(Heritage::name));
        return list;
    }

    public static List<Heritage> all() {
        return List.copyOf(BY_ID.values());
    }

    public static void load(JavaPlugin plugin) {
        File dir = new File(plugin.getDataFolder(), DIR);
        install(plugin, dir);
        BY_ID.clear();
        Logger log = plugin.getLogger();
        File[] files = dir.listFiles((_, name) -> name.endsWith(".yml") && !name.startsWith("."));
        if (files == null) return;
        for (File file : files) {
            String id = file.getName().substring(0, file.getName().length() - 4).toLowerCase(Locale.ROOT);
            Heritage heritage = read(id, YamlConfiguration.loadConfiguration(file), log);
            if (heritage != null) BY_ID.put(id, heritage);
        }
        log.info("Loaded " + BY_ID.size() + " heritages");
    }

    private static @Nullable Heritage read(String id, YamlConfiguration yaml, Logger log) {
        Layer layer = Layer.byId(yaml.getString("layer", ""));
        if (layer == null) {
            log.warning("heritages/" + id + ".yml: 'layer' must be ancestry, class or size");
            return null;
        }
        String iconName = yaml.getString("icon", "paper");
        Material icon = Material.matchMaterial(iconName);
        if (icon == null || !icon.isItem()) {
            log.warning("heritages/" + id + ".yml: unknown icon '" + iconName + "'");
            icon = Material.PAPER;
        }
        List<String> powers = new ArrayList<>();
        for (String power : yaml.getStringList("powers")) {
            String plain = power.toLowerCase(Locale.ROOT);
            powers.add(plain.startsWith("ardanborn:") ? plain.substring("ardanborn:".length()) : plain);
        }
        return new Heritage(id, layer, yaml.getString("name", id), yaml.getString("description", "").strip(), icon,
                yaml.getInt("order", 0), List.copyOf(powers), yaml.getBoolean("enabled", true),
                yaml.getInt("max-players", -1));
    }

    /// Copies or updates the bundled heritage files, leaving edited ones alone.
    private static void install(JavaPlugin plugin, File dir) {
        Logger log = plugin.getLogger();
        if (!dir.isDirectory() && !dir.mkdirs()) {
            log.severe("Could not create " + dir);
            return;
        }
        File hashFile = new File(dir, HASHES);
        YamlConfiguration hashes = YamlConfiguration.loadConfiguration(hashFile);
        int installed = 0;
        int updated = 0;
        int retired = 0;
        java.util.Set<String> bundledKeys = new java.util.HashSet<>();
        try (JarFile jar = new JarFile(jarOf(plugin))) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory() || !name.startsWith(DIR) || !name.endsWith(".yml")) continue;
                String file = name.substring(DIR.length());
                bundledKeys.add(key(file));
                byte[] bundled;
                try (InputStream in = jar.getInputStream(entry)) {
                    bundled = in.readAllBytes();
                }
                String bundledHash = sha1(bundled);
                File target = new File(dir, file);
                String written = hashes.getString(key(file));
                if (!target.exists()) {
                    installed++;
                } else {
                    String current = sha1(Files.readAllBytes(target.toPath()));
                    if (current.equals(bundledHash)) {
                        hashes.set(key(file), bundledHash);
                        continue;
                    }
                    // Edited by the owner (or written by a version that kept no hash): leave it.
                    if (!current.equals(written)) continue;
                    updated++;
                }
                Files.write(target.toPath(), bundled);
                hashes.set(key(file), bundledHash);
            }
            // Heritages we installed that the jar no longer has: gone with their file, if it is as we wrote it.
            for (String k : hashes.getKeys(false)) {
                if (bundledKeys.contains(k) || !k.endsWith("_yml")) continue;
                File target = new File(dir, k.substring(0, k.length() - 4) + ".yml");
                if (target.exists()) {
                    if (!sha1(Files.readAllBytes(target.toPath())).equals(hashes.getString(k))) {
                        log.warning(DIR + target.getName() + " is no longer part of ArdanBorn, but has been edited, so it is kept.");
                        continue;
                    }
                    Files.delete(target.toPath());
                    retired++;
                }
                hashes.set(k, null);
            }
            hashes.options().setHeader(List.of(
                    "Written by ArdanBorn: the hash of each heritage file as it was installed, so that edited files",
                    "are never overwritten by an update. Don't edit this file."));
            hashes.save(hashFile);
        } catch (IOException e) {
            log.severe("Could not install the bundled heritages: " + e.getMessage());
            return;
        }
        if (installed > 0) log.info("Installed " + installed + " heritage file(s) into " + DIR);
        if (updated > 0) log.info("Updated " + updated + " unedited heritage file(s) in " + DIR);
        if (retired > 0) log.info("Removed " + retired + " heritage file(s) no longer part of ArdanBorn from " + DIR);
    }

    private static File jarOf(JavaPlugin plugin) {
        try {
            return new File(plugin.getClass().getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (Exception e) {
            throw new IllegalStateException("Can't find the plugin jar", e);
        }
    }

    /// Dots in file names would nest the YAML keys.
    private static String key(String file) {
        return file.replace('.', '_');
    }

    private static String sha1(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
