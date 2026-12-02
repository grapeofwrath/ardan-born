package dev.grapeofwrath.ardanborn.heritage.powers.hobbit;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Hobbits: there is more to them than meets the eye. */
public final class ToughAsOldTreeRoots extends BasePower {
    public ToughAsOldTreeRoots() {
        super("tough_as_old_tree_roots", "Tough as Old Tree-roots",
                "As Frodo bore the Ring, so do you endure. The Wither deals you 30% less damage, Slowness holds you but half as long, and Darkness cannot touch you.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageEvent.class, Powers::self, (_, e) -> {
            if (e.getCause() == EntityDamageEvent.DamageCause.WITHER) e.setDamage(e.getDamage() * 0.7);
        });
        hooks.onActive(EntityPotionEffectEvent.class, Powers::self, (p, e) -> {
            PotionEffect added = e.getNewEffect();
            if (added == null) return;
            if (added.getType() == PotionEffectType.DARKNESS) {
                e.setCancelled(true);
                return;
            }
            // Our own re-added, halved effect comes back with cause PLUGIN, so it isn't halved again.
            if (added.getType() != PotionEffectType.SLOWNESS || added.isInfinite()
                    || e.getCause() == EntityPotionEffectEvent.Cause.PLUGIN) return;
            e.setCancelled(true);
            PotionEffect halved = added.withDuration(Math.max(1, added.getDuration() / 2));
            p.getScheduler().run(Effects.plugin(), _ -> p.addPotionEffect(halved), null);
        });
    }
}
