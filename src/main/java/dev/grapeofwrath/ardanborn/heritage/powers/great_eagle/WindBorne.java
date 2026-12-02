package dev.grapeofwrath.ardanborn.heritage.powers.great_eagle;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.event.entity.EntityDamageEvent;

/** Great Eagle: the air will not let you fall hard. */
public final class WindBorne extends BasePower {
    public WindBorne() {
        super("wind_borne", "Wind-borne",
                "The air is your country, and it does not cast you down: you take no hurt from falling. Yet a floor of magma will still burn you.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageEvent.class, Powers::self, (_, e) -> {
            if (e.getCause() == EntityDamageEvent.DamageCause.FALL) e.setCancelled(true);
        });
    }
}
