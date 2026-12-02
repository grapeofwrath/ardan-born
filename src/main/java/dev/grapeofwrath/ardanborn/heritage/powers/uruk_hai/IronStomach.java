package dev.grapeofwrath.ardanborn.heritage.powers.uruk_hai;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Uruk-hai: nothing spoils. */
public final class IronStomach extends BasePower {
    public IronStomach() {
        super("iron_stomach", "Iron Stomach",
                "No foul meat can harm you. Rotten flesh, spider eyes, poisonous potatoes and the like bring upon you no ill effects.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityPotionEffectEvent.class, Powers::self, (_, e) -> {
            if (e.getCause() != EntityPotionEffectEvent.Cause.FOOD) return;
            PotionEffect added = e.getNewEffect();
            if (added == null) return;
            PotionEffectType type = added.getType();
            if (type == PotionEffectType.HUNGER || type == PotionEffectType.POISON || type == PotionEffectType.NAUSEA) {
                e.setCancelled(true);
            }
        });
    }
}
