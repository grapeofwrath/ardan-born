package dev.grapeofwrath.ardanborn.heritage.powers.uruk_hai;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.powers.shared.NightSight;
import org.bukkit.entity.Player;

/** Uruk-hai: bred in the pits of Isengard. */
public final class EyesOfTheDark extends BasePower {
    public EyesOfTheDark() {
        super("eyes_of_the_dark", "Eyes of the Dark",
                "Bred in the pits beneath Isengard, you see in the dark as well as by day, save beneath the water.");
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
