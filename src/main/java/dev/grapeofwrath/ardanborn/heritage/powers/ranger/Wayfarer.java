package dev.grapeofwrath.ardanborn.heritage.powers.ranger;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.event.entity.FoodLevelChangeEvent;

import java.util.concurrent.ThreadLocalRandom;

/** Ranger. */
public final class Wayfarer extends BasePower {
    public Wayfarer() {
        super("wayfarer", "Wayfarer",
                "The long road is home to you. A quarter of the time, when hunger should grow in you, it does not.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(FoodLevelChangeEvent.class, Powers::self, (p, e) -> {
            if (e.getFoodLevel() < p.getFoodLevel() && ThreadLocalRandom.current().nextDouble() < 0.25) e.setCancelled(true);
        });
    }
}
