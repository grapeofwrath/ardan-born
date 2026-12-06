package dev.grapeofwrath.ardanborn.heritage.powers.silvan;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.powers.apothecary.PotionMaster;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.potion.PotionEffect;

/** Silvan Elves: used to the Elvenking's strong wine. */
public final class WineOfDorwinion extends BasePower {
    public static final String ID = "wine_of_dorwinion";
    private static final double LONGER = 1.25;

    public WineOfDorwinion() {
        super(ID, "Wine of Dorwinion",
                "Strong was the wine of Dorwinion that the Elvenking drank, and his people with him. The potions you drink abide upon you a quarter longer.");
    }

    /** How much longer the potions this player drinks last: 1.25 with this power, else 1. */
    public static double factor(Player player) {
        return PlayerHeritage.has(player, ID) ? LONGER : 1;
    }

    /// The drunk effect is given again, longer. That second giving isn't a drink, so it isn't lengthened twice.
    /// A Herbalist's Potion Master gives the drink again itself, and lengthens it by [#factor] as it does.
    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityPotionEffectEvent.class, e -> e.getEntity() instanceof Player p ? p : null, (p, e) -> {
            if (e.getCause() != EntityPotionEffectEvent.Cause.POTION_DRINK) return;
            if (PlayerHeritage.has(p, PotionMaster.ID)) return;
            if (e.getAction() != EntityPotionEffectEvent.Action.ADDED
                    && e.getAction() != EntityPotionEffectEvent.Action.CHANGED) return;
            PotionEffect effect = e.getNewEffect();
            if (effect == null || effect.isInfinite() || effect.getDuration() < 2) return;
            e.setCancelled(true);
            p.addPotionEffect(effect.withDuration((int) Math.round(effect.getDuration() * LONGER)));
        });
    }
}
