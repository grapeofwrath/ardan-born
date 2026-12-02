package dev.grapeofwrath.ardanborn.heritage.powers.silvan;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Spider;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** Silvan Elves: hunters of the spiders of Mirkwood. */
public final class BaneOfMirkwood extends BasePower {
    public BaneOfMirkwood() {
        super("bane_of_mirkwood", "Bane of Mirkwood",
                "Seldom do the archers of the wood fail of their mark. In a forest, taiga, jungle or grove your arrows deal 20% more damage; and to spiders and cave spiders they deal 50% more.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageByEntityEvent.class,
                e -> e.getDamager() instanceof AbstractArrow arrow && arrow.getShooter() instanceof Player p ? p : null,
                (p, e) -> {
                    double multiplier = 1.0;
                    // Cave spiders are spiders too.
                    if (e.getEntity() instanceof Spider) multiplier *= 1.5;
                    if (Powers.inWoodland(p)) multiplier *= 1.2;
                    e.setDamage(e.getDamage() * multiplier);
                });
    }
}
