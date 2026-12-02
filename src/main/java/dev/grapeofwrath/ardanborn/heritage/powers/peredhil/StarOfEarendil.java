package dev.grapeofwrath.ardanborn.heritage.powers.peredhil;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

/** Peredhil: Eärendil, their father, sails the sky as the evening star. */
public final class StarOfEarendil extends BasePower {
    public StarOfEarendil() {
        super("star_of_earendil", "Star of Eärendil",
                "Your father sails the night sky, and his star is the hope of many. Beneath it you are slowly healed, and the dark is clear to you.");
    }

    @Override
    public void tick(Player p) {
        World world = p.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) return;
        long time = world.getTime();
        if (time < 13000 || time > 23000) return; // night only
        if (p.getEyeLocation().getBlock().getLightFromSky() < 15) return; // open sky only
        Powers.effect(p, PotionEffectType.REGENERATION, 60, 0);
        Powers.effect(p, PotionEffectType.NIGHT_VISION, 320, 0);
    }
}
