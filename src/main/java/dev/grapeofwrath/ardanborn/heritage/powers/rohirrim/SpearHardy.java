package dev.grapeofwrath.ardanborn.heritage.powers.rohirrim;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.mounts.RohirrimDamage;

/** Rohirrim: the spear is the Riders' weapon. */
public final class SpearHardy extends BasePower {
    private static final String ID = "spear_hardy";

    public SpearHardy() {
        super(ID, "Spear-hardy",
                "Long have the Riders borne the ash spear. In your hand a spear deals 15% more damage, whether you ride or go on foot.");
        RohirrimDamage.add(p -> p.getInventory().getItemInMainHand().getType().name().endsWith("_SPEAR")
                && PlayerHeritage.has(p, ID) ? 0.15 : 0);
    }
}
