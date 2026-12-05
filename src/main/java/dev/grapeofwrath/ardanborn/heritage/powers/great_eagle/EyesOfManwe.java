package dev.grapeofwrath.ardanborn.heritage.powers.great_eagle;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.heritage.powers.shared.NightSight;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

/// Great Eagle: Night Vision whenever above Y 100, flying or standing on a height.
public final class EyesOfManwe extends BasePower {
    public static final String ID = "eyes_of_manwe";
    private static final double HEIGHT = 100;
    /// Long enough that the screen never flickers as it runs low; the same as [NightSight].
    private static final int TICKS = 320;

    public EyesOfManwe() {
        super(ID, "Eyes of Manwë",
                "Through the eyes of his Eagles Manwë beheld the world from afar, and the dark does not blind them: whenever you are above Y 100, you have Night Vision.");
    }

    @Override
    public void tick(Player p) {
        if (p.getLocation().getY() > HEIGHT) {
            Powers.effect(p, PotionEffectType.NIGHT_VISION, TICKS, 0);
        } else {
            NightSight.stopOwn(p);
        }
    }

    @Override
    public void lose(Player p) {
        NightSight.stopOwn(p);
    }
}
