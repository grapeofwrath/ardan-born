package dev.grapeofwrath.ardanborn.heritage.powers.warrior;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import io.papermc.paper.event.player.PlayerShieldDisableEvent;
import org.bukkit.Sound;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

/// Warrior: the shield does not break. A melee blow blocked with a shield sends a quarter of its damage back at
/// the one who struck it, and an axe can't disable the shield.
public final class Unyielding extends BasePower {
    private static final double RETURNED = 0.25;

    public Unyielding() {
        super("unyielding", "Unyielding",
                "The shield of a Warrior does not break. A melee blow you block sends a quarter of its weight back upon the one who struck it, and axes can't disable your shield.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerShieldDisableEvent.class, PlayerShieldDisableEvent::getPlayer, (_, e) -> e.setCancelled(true));
        hooks.on(EntityDamageByEntityEvent.class, EventPriority.MONITOR, true, Powers::self, (p, e) -> {
            if (!Powers.isMelee(e) || !(e.getDamager() instanceof LivingEntity attacker) || attacker.equals(p)) return;
            @SuppressWarnings("deprecation") // the only way to read what a shield took
            double blocked = -e.getDamage(EntityDamageEvent.DamageModifier.BLOCKING);
            if (blocked <= 0) return;
            double back = blocked * RETURNED;
            // Next tick, so the blow returned is not dealt inside the blow that caused it. As thorns, so melee
            // bonuses (First Strike and the like) don't add to it.
            attacker.getScheduler().run(Effects.plugin(), _ -> {
                if (!attacker.isValid() || attacker.isDead() || !p.isOnline()) return;
                Effects.strike(attacker, back, p, DamageType.THORNS);
                p.getWorld().playSound(p.getLocation(), Sound.ITEM_SHIELD_BLOCK, 0.8f, 0.7f);
            }, null);
        });
    }
}
