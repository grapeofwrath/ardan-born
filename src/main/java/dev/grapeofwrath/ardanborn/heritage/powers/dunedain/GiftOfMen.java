package dev.grapeofwrath.ardanborn.heritage.powers.dunedain;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.event.player.PlayerExpChangeEvent;

/** Dúnedain: the Gift of Men. */
public final class GiftOfMen extends BasePower {
    public GiftOfMen() {
        super("gift_of_men", "Gift of Men",
                "Swift are Men to learn, having little time for it: from every deed and labor you draw 25% more experience.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerExpChangeEvent.class, PlayerExpChangeEvent::getPlayer, (_, e) -> {
            int amount = e.getAmount();
            if (amount > 0) e.setAmount((int) Math.ceil(amount * 1.25));
        });
    }
}
