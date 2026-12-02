package dev.grapeofwrath.ardanborn.heritage.powers.hobbit;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.event.player.PlayerItemConsumeEvent;

/** Hobbits: food is a joy. */
public final class SecondBreakfast extends BasePower {
    public SecondBreakfast() {
        super("second_breakfast", "Second Breakfast",
                "None know better than Hobbits how to honor a meal. Food restores to you 1 hunger point more, and a little more saturation.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerItemConsumeEvent.class, PlayerItemConsumeEvent::getPlayer, (p, e) -> {
            if (!e.getItem().getType().isEdible()) return;
            p.setFoodLevel(Math.min(20, p.getFoodLevel() + 1));
            p.setSaturation(Math.min(p.getFoodLevel(), p.getSaturation() + 2f));
        });
    }
}
