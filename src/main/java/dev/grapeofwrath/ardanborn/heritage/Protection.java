package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/// Keeps a player from harm while they choose their heritage, and for 5 seconds after: they take no damage, and
/// no creature takes them as its target. The void and `/kill` still reach them.
public final class Protection implements Listener {
    private static final long AFTER_MS = 5_000;

    private static final Set<UUID> CHOOSING = new HashSet<>();
    private static final Map<UUID, Long> UNTIL = new HashMap<>();

    public static void begin(Player player) {
        CHOOSING.add(player.getUniqueId());
        UNTIL.remove(player.getUniqueId());
    }

    public static void end(Player player) {
        if (CHOOSING.remove(player.getUniqueId())) {
            UNTIL.put(player.getUniqueId(), System.currentTimeMillis() + AFTER_MS);
        }
    }

    public static boolean protectedNow(Player player) {
        if (CHOOSING.contains(player.getUniqueId())) return true;
        Long until = UNTIL.get(player.getUniqueId());
        if (until == null) return false;
        if (until > System.currentTimeMillis()) return true;
        UNTIL.remove(player.getUniqueId());
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !protectedNow(player)) return;
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.VOID || cause == EntityDamageEvent.DamageCause.KILL) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTarget(EntityTargetLivingEntityEvent event) {
        if (event.getTarget() instanceof Player player && protectedNow(player)) event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        CHOOSING.remove(event.getPlayer().getUniqueId());
        UNTIL.remove(event.getPlayer().getUniqueId());
        HeritageScreen.forget(event.getPlayer());
    }
}
