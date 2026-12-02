package dev.grapeofwrath.ardanborn.heritage.powers.teleri;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.event.entity.EntityAirChangeEvent;

/** Teleri: breath of the sea. */
public final class BreathOfTheSea extends BasePower {
    public BreathOfTheSea() {
        super("breath_of_the_sea", "Breath of the Sea",
                "The Teleri were born beside the shore, and water is to you as air: you may breathe beneath it without end.");
    }

    /// Air never runs down, so the bubbles never even start to drop.
    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityAirChangeEvent.class, Powers::self, (p, e) -> {
            if (e.getAmount() < p.getRemainingAir()) e.setCancelled(true);
        });
    }
}
