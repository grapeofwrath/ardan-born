package dev.grapeofwrath.ardanborn.heritage.powers.hobbit;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

/** Hobbits: good fortune. */
public final class FortunateFolk extends BasePower {
    public FortunateFolk() {
        super("fortunate_folk", "Fortunate Folk",
                "Fortune goes ever beside the Hobbits. You have Luck without end, and your fishing and your findings are the better for it.");
    }

    @Override
    public void tick(Player p) {
        Powers.effect(p, PotionEffectType.LUCK, 100, 0);
    }
}
