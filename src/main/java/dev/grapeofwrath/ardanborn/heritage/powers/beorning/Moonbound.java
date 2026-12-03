package dev.grapeofwrath.ardanborn.heritage.powers.beorning;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.MoonSense;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

/** Beorning: strongest under the moon. */
public final class Moonbound extends BasePower {
    public Moonbound() {
        super("moonbound", "Moonbound",
                "By night the strength of the skin-changer awakes, and you have Strength I. When the moon is gibbous you have Speed also; and when it is full, Strength II, Speed and Resistance. At each nightfall you know the moon, and how many nights remain until it is full.");
    }

    @Override
    public void tick(Player p) {
        World world = p.getWorld();
        if (!Powers.isNight(world)) return;
        MoonSense.tellAtNightfall(p);
        // 0 = full moon, 1 and 7 = gibbous, 4 = new moon
        switch (Powers.moonPhase(world)) {
            case 0 -> {
                Powers.effect(p, PotionEffectType.STRENGTH, 60, 1);
                Powers.effect(p, PotionEffectType.SPEED, 60, 0);
                Powers.effect(p, PotionEffectType.RESISTANCE, 60, 0);
            }
            case 1, 7 -> {
                Powers.effect(p, PotionEffectType.STRENGTH, 60, 0);
                Powers.effect(p, PotionEffectType.SPEED, 60, 0);
            }
            default -> Powers.effect(p, PotionEffectType.STRENGTH, 60, 0);
        }
    }
}
