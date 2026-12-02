package dev.grapeofwrath.ardanborn.heritage.powers.dwarf;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

/** Dwarves: at home in the deep places. */
public final class DelversInstinct extends BasePower {
    public DelversInstinct() {
        super("delvers_instinct", "Delver's Instinct",
                "In deep and unlit tunnels, below the level of the sea and out of the sky's light, your hands are given Haste, and you see by the touch of stone.");
    }

    @Override
    public void tick(Player p) {
        if (!Powers.inTheDeep(p)) return;
        Powers.effect(p, PotionEffectType.HASTE, 60, 0);
        Powers.effect(p, PotionEffectType.NIGHT_VISION, 320, 0);
    }
}
