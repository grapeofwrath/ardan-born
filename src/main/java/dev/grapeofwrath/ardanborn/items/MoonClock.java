package dev.grapeofwrath.ardanborn.items;

import dev.grapeofwrath.ardanborn.heritage.Powers;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/// A clock hung in an item frame (glowing or not) tells anyone who looks at it the phase of the moon, and how
/// many nights remain until it is full.
public final class MoonClock {
    private static final long EVERY_TICKS = 10;
    /// How near the frame must be, as for reaching a block.
    private static final int RANGE = 5;

    private MoonClock() {}

    public static void register(Plugin plugin) {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                Entity target = player.getTargetEntity(RANGE);
                if (!(target instanceof ItemFrame frame) || frame.getItem().getType() != Material.CLOCK) continue;
                Notices.actionBar(player, Component.text(reading(player.getWorld()), NamedTextColor.AQUA));
            }
        }, EVERY_TICKS, EVERY_TICKS);
    }

    private static String reading(World world) {
        if (world.getEnvironment() != World.Environment.NORMAL) return "The hand wanders, for no moon is seen here.";
        String phase = Powers.moonPhaseName(world);
        int nights = Powers.nightsUntilFullMoon(world);
        boolean night = Powers.isNight(world);
        String moon = night ? "The moon is " + phase + "." : "Tonight the moon will be " + phase + ".";
        if (nights == 0) return moon;
        return moon + " " + (nights == 1 ? "Full tomorrow night." : "Full in " + nights + " nights.");
    }
}
