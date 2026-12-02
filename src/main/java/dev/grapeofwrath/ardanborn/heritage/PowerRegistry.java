package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/// Every power, and which of them each online player has.
///
/// A player's powers are worked out from their heritage when they join and whenever it changes; [Power#gain] and
/// [Power#lose] run for the difference.
public final class PowerRegistry implements Listener {
    private static final Map<String, Power> POWERS = new LinkedHashMap<>();
    private static final Map<UUID, Set<String>> HELD = new HashMap<>();
    private static @Nullable JavaPlugin plugin;

    private PowerRegistry() {}

    public static void start(JavaPlugin owner, List<Power> powers) {
        plugin = owner;
        POWERS.clear();
        PowerDispatcher dispatcher = new PowerDispatcher(owner);
        for (Power power : powers) {
            if (POWERS.putIfAbsent(power.id(), power) != null) {
                throw new IllegalStateException("Two powers have the id " + power.id());
            }
            dispatcher.collect(power);
        }
        dispatcher.register();
        owner.getServer().getPluginManager().registerEvents(new PowerRegistry(), owner);
        warnUnknown(owner);
        Bukkit.getScheduler().runTaskTimer(owner, PowerRegistry::tickAll, 20L, 20L);
        for (Player player : Bukkit.getOnlinePlayers()) refresh(player);
    }

    public static @Nullable Power byId(String id) {
        return POWERS.get(id);
    }

    public static Collection<Power> all() {
        return POWERS.values();
    }

    public static boolean has(Player player, String powerId) {
        Set<String> held = HELD.get(player.getUniqueId());
        return held != null && held.contains(powerId);
    }

    /** The powers a player has now, in their heritages' order. */
    public static List<Power> of(Player player) {
        Set<String> held = HELD.get(player.getUniqueId());
        if (held == null) return List.of();
        return held.stream().map(POWERS::get).filter(java.util.Objects::nonNull).toList();
    }

    /// Works a player's powers out again from their heritage, gaining and losing the difference.
    public static void refresh(Player player) {
        Set<String> wanted = new LinkedHashSet<>();
        for (Heritage heritage : PlayerHeritage.heritagesOf(player.getUniqueId()).values()) {
            for (String id : heritage.powers()) {
                if (POWERS.containsKey(id)) wanted.add(id);
            }
        }
        Set<String> before = HELD.getOrDefault(player.getUniqueId(), Set.of());
        HELD.put(player.getUniqueId(), wanted);
        for (String id : before) {
            if (!wanted.contains(id)) guarded(id, () -> {
                POWERS.get(id).lose(player);
                POWERS.get(id).forsake(player);
            });
        }
        for (String id : wanted) {
            if (!before.contains(id)) guarded(id, () -> POWERS.get(id).gain(player));
        }
    }

    /** Takes every power from every online player: for shutdown, so no modifier is left behind. */
    public static void loseAll() {
        for (Player player : Bukkit.getOnlinePlayers()) drop(player);
    }

    private static void drop(Player player) {
        Set<String> held = HELD.remove(player.getUniqueId());
        if (held == null) return;
        for (String id : held) guarded(id, () -> POWERS.get(id).lose(player));
    }

    private static void tickAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Set<String> held = HELD.get(player.getUniqueId());
            if (held == null || player.isDead()) continue;
            for (String id : List.copyOf(held)) guarded(id, () -> POWERS.get(id).tick(player));
        }
    }

    private static void guarded(String id, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            if (plugin != null) plugin.getLogger().log(Level.SEVERE, "Power " + id + " failed", e);
        }
    }

    private static void warnUnknown(JavaPlugin owner) {
        for (Heritage heritage : Heritages.all()) {
            for (String id : heritage.powers()) {
                if (!POWERS.containsKey(id)) {
                    owner.getLogger().warning("heritages/" + heritage.id() + ".yml lists an unknown power: " + id);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        refresh(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        drop(event.getPlayer());
    }
}
