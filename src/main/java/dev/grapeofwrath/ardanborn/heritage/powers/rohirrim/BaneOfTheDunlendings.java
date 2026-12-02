package dev.grapeofwrath.ardanborn.heritage.powers.rohirrim;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.entity.Illager;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** Rohirrim: old foes of the raiders out of Dunland. */
public final class BaneOfTheDunlendings extends BasePower {
    public BaneOfTheDunlendings() {
        super("bane_of_the_dunlendings", "Bane of the Dunlendings",
                "Long was the hatred between the Mark and the raiders out of Dunland. Illagers take 20% more damage from your blows and your arrows.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageByEntityEvent.class,
                e -> e.getDamager() instanceof Projectile shot && shot.getShooter() instanceof Player shooter
                        ? shooter : Effects.swingAttacker(e),
                (_, e) -> {
                    if (e.getEntity() instanceof Illager) e.setDamage(e.getDamage() * 1.2);
                });
    }
}
