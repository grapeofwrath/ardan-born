package dev.grapeofwrath.ardanborn.heritage.powers.shared;

import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/// Night Vision while out of water, for the powers that give it (Light of the Eldar, Eyes of the Dark). Long
/// enough that the screen never flickers as it runs low; milk takes it only until the next second.
public final class NightSight {
    private static final int TICKS = 320;

    private NightSight() {}

    public static void tick(Player p) {
        if (!p.isInWater()) {
            Powers.effect(p, PotionEffectType.NIGHT_VISION, TICKS, 0);
            return;
        }
        stopOwn(p);
    }

    public static void stopOwn(Player p) {
        PotionEffect current = p.getPotionEffect(PotionEffectType.NIGHT_VISION);
        if (current != null && current.isAmbient() && current.getDuration() <= TICKS) {
            p.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
    }
}
