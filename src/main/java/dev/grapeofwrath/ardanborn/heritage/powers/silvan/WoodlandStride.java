package dev.grapeofwrath.ardanborn.heritage.powers.silvan;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

/** Silvan Elves: at home beneath the trees. */
public final class WoodlandStride extends BasePower {
    public WoodlandStride() {
        super("woodland_stride", "Woodland Stride",
                "In forests, taigas, jungles and groves the wood itself hastens your feet, and you are given Speed.");
    }

    @Override
    public void tick(Player p) {
        if (Powers.inWoodland(p)) Powers.effect(p, PotionEffectType.SPEED, 60, 0);
    }
}
