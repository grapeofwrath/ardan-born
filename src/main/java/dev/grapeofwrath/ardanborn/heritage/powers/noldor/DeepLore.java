package dev.grapeofwrath.ardanborn.heritage.powers.noldor;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.event.enchantment.EnchantItemEvent;

/** Noldor: lore and craft. */
public final class DeepLore extends BasePower {
    public DeepLore() {
        super("deep_lore", "Deep Lore",
                "Long did the Noldor study, and great is their lore: to enchant costs you one experience level fewer.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EnchantItemEvent.class, EnchantItemEvent::getEnchanter, (_, e) -> {
            int minimum = e.whichButton() + 1;
            e.setExpLevelCost(Math.max(minimum, e.getExpLevelCost() - 1));
        });
    }
}
