package dev.grapeofwrath.ardanborn.heritage.powers.shared;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Noldor and Peredhil: the Elves do not sicken. */
public final class UndyingBody extends BasePower {
    public UndyingBody() {
        super("undying_body", "Undying Body",
                "The Eldar do not sicken as Men do, and neither Poison nor Hunger has any power upon you.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityPotionEffectEvent.class, Powers::self, (_, e) -> {
            PotionEffect added = e.getNewEffect();
            if (added == null) return;
            PotionEffectType type = added.getType();
            if (type == PotionEffectType.POISON || type == PotionEffectType.HUNGER) e.setCancelled(true);
        });
    }
}
