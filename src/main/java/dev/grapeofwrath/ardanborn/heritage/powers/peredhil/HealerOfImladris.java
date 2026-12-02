package dev.grapeofwrath.ardanborn.heritage.powers.peredhil;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.event.entity.EntityRegainHealthEvent;

/** Peredhil: Elrond, the healer of Imladris. */
public final class HealerOfImladris extends BasePower {
    public HealerOfImladris() {
        super("healer_of_imladris", "Healer of Imladris",
                "The gift of Elrond is yours also. By healing potions, Regeneration and golden apples you are healed 50% more.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityRegainHealthEvent.class, Powers::self, (_, e) -> {
            EntityRegainHealthEvent.RegainReason reason = e.getRegainReason();
            if (reason == EntityRegainHealthEvent.RegainReason.MAGIC
                    || reason == EntityRegainHealthEvent.RegainReason.MAGIC_REGEN) e.setAmount(e.getAmount() * 1.5);
        });
    }
}
