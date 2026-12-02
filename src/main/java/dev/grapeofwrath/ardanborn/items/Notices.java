package dev.grapeofwrath.ardanborn.items;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/// Action bar messages that stay long enough to read. The client shows one for only about 1.5 seconds, so it is
/// sent again each second until it has held for 3. A newer message for the same player takes the place of the older.
public final class Notices {
    private static final int RESENDS = 2;
    private static final long PERIOD_TICKS = 20;

    private static final Map<UUID, BukkitTask> holding = new HashMap<>();

    private Notices() {}

    public static void actionBar(Player player, Component message) {
        UUID id = player.getUniqueId();
        BukkitTask before = holding.remove(id);
        if (before != null) before.cancel();
        player.sendActionBar(message);
        BukkitTask task = new BukkitRunnable() {
            private int sent = 0;

            @Override
            public void run() {
                if (!player.isOnline() || sent++ >= RESENDS) {
                    cancel();
                    BukkitTask current = holding.get(id);
                    if (current != null && current.getTaskId() == getTaskId()) holding.remove(id);
                    return;
                }
                player.sendActionBar(message);
            }
        }.runTaskTimer(Effects.plugin(), PERIOD_TICKS, PERIOD_TICKS);
        holding.put(id, task);
    }
}
