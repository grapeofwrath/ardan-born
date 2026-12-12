package dev.grapeofwrath.ardanborn.heritage.powers.loremaster;

import dev.grapeofwrath.ardanborn.heritage.BasePower;

/// Loremaster: the Loremaster's own enchantments join the pool of their enchanting table. The rolling is done by
/// [LoremasterTable], which asks whether the player has this power.
public final class LoreOfTheWise extends BasePower {
    public LoreOfTheWise() {
        super("lore_of_the_wise", "Lore of the Wise",
                "Much is known to the wise that others have forgotten. At your enchanting table the enchantments of the Loremasters may be given, which no other table, trader or treasure holds; and once given, they serve any who bear them.");
    }
}
