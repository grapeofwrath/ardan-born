package dev.grapeofwrath.ardanborn.heritage;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.powers.fisherman.DeagolsLuck;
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

import java.util.ArrayList;
import java.util.List;

/// Those whose powers answer to the moon (Smith's Mark, Déagol's Luck, Moonbound) are told at nightfall what moon is rising and how
/// many nights remain until it is full. Once a night: the night is kept on the player, and shared by both powers, so
/// one who has several is told once.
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
        boolean smith = SmithsMark.isSmith(p);
        boolean fisherman = DeagolsLuck.isFisherman(p);
        int works = smith ? SmithsMark.moonlitLeftTonight(p) : -1;
        int books = fisherman ? DeagolsLuck.booksLeftTonight(p) : -1;
        // A single gift, already spent, with no bear to speak first.
        if (!beorning && smith != fisherman && (works == 0 || books == 0)) {
            return smith ? "The moon is full, but it has no more to give your work this night."
                    : "The moon is full, but the water has no more to give this night.";
        }
        List<String> lines = new ArrayList<>();
        lines.add(beorning ? "The moon is full, and the bear awakes." : "The moon is full.");
        if (smith) lines.add(switch (works) {
            case 0 -> "The moon has no more to give your work this night.";
            case 1 -> "One work of moonlight remains to you tonight.";
            default -> (works == 2 ? "Two" : String.valueOf(works)) + " works of moonlight remain to you tonight.";
        });
        if (fisherman) lines.add(switch (books) {
            case 0 -> "The water has no more to give this night.";
            case 1 -> "One book of moonlight remains to you in the water tonight.";
            default -> (books == 2 ? "Two" : String.valueOf(books)) + " books of moonlight remain to you in the water tonight.";
        });
        return String.join(" ", lines);
    }
}
