package dev.grapeofwrath.ardanborn.heritage.powers.noldor;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.event.player.PlayerItemDamageEvent;

import java.util.concurrent.ThreadLocalRandom;

/** Noldor: the work of their hands endures. */
public final class ElvenWrought extends BasePower {
    public ElvenWrought() {
        super("elven_wrought", "Elven-wrought",
                "What the Elves have made endures. Your tools, weapons and armor have a 40% chance to take no wear when they are used.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(PlayerItemDamageEvent.class, PlayerItemDamageEvent::getPlayer, (_, e) -> {
            if (ThreadLocalRandom.current().nextDouble() < 0.4) e.setCancelled(true);
        });
    }
}
