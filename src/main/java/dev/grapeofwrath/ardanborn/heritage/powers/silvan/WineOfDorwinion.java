package dev.grapeofwrath.ardanborn.heritage.powers.silvan;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.potion.PotionEffect;

/** Silvan Elves: used to the Elvenking's strong wine. */
public final class WineOfDorwinion extends BasePower {
    private static final double LONGER = 1.25;

    public WineOfDorwinion() {
        super("wine_of_dorwinion", "Wine of Dorwinion",
                "Strong was the wine of Dorwinion that the Elvenking drank, and his people with him. The potions you drink abide upon you a quarter longer.");
    }

    /// The drunk effect is given again, longer. That second giving isn't a drink, so it isn't lengthened twice.
    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityPotionEffectEvent.class, e -> e.getEntity() instanceof Player p ? p : null, (p, e) -> {
            if (e.getCause() != EntityPotionEffectEvent.Cause.POTION_DRINK) return;
            if (e.getAction() != EntityPotionEffectEvent.Action.ADDED
                    && e.getAction() != EntityPotionEffectEvent.Action.CHANGED) return;
            PotionEffect effect = e.getNewEffect();
            if (effect == null || effect.isInfinite() || effect.getDuration() < 2) return;
            e.setCancelled(true);
            p.addPotionEffect(effect.withDuration((int) Math.round(effect.getDuration() * LONGER)));
        });
    }
}
