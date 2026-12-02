package dev.grapeofwrath.ardanborn.heritage.powers.minstrel;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.potion.PotionEffectType;

/** Minstrel. */
public final class SilverTongue extends BasePower {
    public SilverTongue() {
        super("silver_tongue", "Silver Tongue",
                "Villagers and wandering traders warm to your speech. Near them you are as the Hero of the Village, and their trades are cheaper.");
    }

    @Override
    public void tick(Player p) {
        for (Entity near : p.getNearbyEntities(8, 4, 8)) {
            if (near instanceof Villager || near instanceof WanderingTrader) {
                Powers.effect(p, PotionEffectType.HERO_OF_THE_VILLAGE, 60, 0);
                return;
            }
        }
    }
}
