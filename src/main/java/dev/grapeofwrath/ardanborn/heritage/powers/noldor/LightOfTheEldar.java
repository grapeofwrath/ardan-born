package dev.grapeofwrath.ardanborn.heritage.powers.noldor;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.powers.shared.NightSight;
import org.bukkit.entity.Player;

/** Noldor: the light of the Two Trees lingers in their eyes. */
public final class LightOfTheEldar extends BasePower {
    public LightOfTheEldar() {
        super("light_of_the_eldar", "Light of the Eldar",
                "The Noldor beheld the light of the Two Trees, and it lingers yet in their eyes: the dark is no darkness to you, save beneath the water.");
    }

    @Override
    public void tick(Player player) {
        NightSight.tick(player);
    }

    @Override
    public void lose(Player player) {
        NightSight.stopOwn(player);
    }
}
