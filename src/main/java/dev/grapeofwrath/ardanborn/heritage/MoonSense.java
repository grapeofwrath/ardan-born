package dev.grapeofwrath.ardanborn.heritage;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.powers.smith.SmithsMark;
import dev.grapeofwrath.ardanborn.items.Notices;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/// Those whose powers answer to the moon (Smith's Mark, Moonbound) are told at nightfall what moon is rising and how
/// many nights remain until it is full. Once a night: the night is kept on the player, and shared by both powers, so
/// one who has both is told once.
public final class MoonSense {
    private static final NamespacedKey TOLD = Keys.key("moon_told");
    private static final String BEORNING_POWER = "moonbound";

    private MoonSense() {}

    /** Call from a power's tick. Does nothing by day, outside the Overworld, or once told this night. */
    public static void tellAtNightfall(Player p) {
        World world = p.getWorld();
        if (!Powers.isNight(world)) return;
        long night = world.getFullTime() / 24000L;
        PersistentDataContainer pdc = p.getPersistentDataContainer();
        if (pdc.getOrDefault(TOLD, PersistentDataType.LONG, -1L) == night) return;
        pdc.set(TOLD, PersistentDataType.LONG, night);
        Notices.actionBar(p, Component.text(message(p, world), NamedTextColor.AQUA));
        // Heard by this player alone: a chime, and under a full moon a deeper bell.
        if (Powers.nightsUntilFullMoon(world) == 0) {
            p.playSound(p.getLocation(), Sound.BLOCK_BELL_RESONATE, SoundCategory.PLAYERS, 0.6f, 0.8f);
        } else {
            p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1f, 0.8f);
        }
    }

    private static String message(Player p, World world) {
        int nights = Powers.nightsUntilFullMoon(world);
        if (nights > 0) {
            return "The moon is " + Powers.moonPhaseName(world) + ". "
                    + (nights == 1 ? "Full tomorrow night." : "Full in " + nights + " nights.");
        }
        boolean beorning = PlayerHeritage.has(p, BEORNING_POWER);
        String bear = "The moon is full, and the bear awakes.";
        if (!SmithsMark.isSmith(p)) return bear;
        int left = SmithsMark.moonlitLeftTonight(p);
        String forge = switch (left) {
            case 0 -> beorning ? "The moon has no more to give your work this night."
                    : "The moon is full, but it has no more to give your work this night.";
            case 1 -> "One work of moonlight remains to you tonight.";
            default -> (left == 2 ? "Two" : String.valueOf(left)) + " works of moonlight remain to you tonight.";
        };
        if (beorning) return bear + " " + forge;
        return left == 0 ? forge : "The moon is full. " + forge;
    }
}
