package dev.grapeofwrath.ardanborn.heritage.powers.rohirrim;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.mounts.Riding;
import dev.grapeofwrath.ardanborn.mounts.RohirrimDamage;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** Rohirrim: the charge of the Riders. */
public final class ChargeOfTheMark extends BasePower {
    private static final String ID = "charge_of_the_mark";
    private static final int GALLOP_TICKS = 60; // 3 seconds

    public ChargeOfTheMark() {
        super(ID, "Charge of the Mark",
                "Fell is the charge of the Riders. From the saddle your blows deal 20% more damage; and when you have galloped for 3 seconds, your next blow hurls a monster back.");
        RohirrimDamage.add(p -> Riding.mounted(p) && PlayerHeritage.has(p, ID) ? 0.2 : 0);
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageByEntityEvent.class, Effects::meleeAttacker, (p, e) -> {
            if (!(e.getEntity() instanceof Enemy) || !(e.getEntity() instanceof LivingEntity foe)) return;
            if (Riding.gallopTicks(p) < GALLOP_TICKS) return;
            Riding.restartGallop(p);
            Effects.push(foe, p.getLocation(), 1.0);
        });
    }
}
