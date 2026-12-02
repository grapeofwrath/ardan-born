package dev.grapeofwrath.ardanborn.heritage.powers.burglar;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.util.Vector;

/** Burglar. */
public final class Backstab extends BasePower {
    public Backstab() {
        super("backstab", "Backstab",
                "From behind, your melee hits deal 35% more damage; and if your foe has not perceived you, 50% more.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDamageByEntityEvent.class, Powers::meleeBy, (p, e) -> {
            if (!(e.getEntity() instanceof LivingEntity victim)) return;
            Vector a = p.getLocation().getDirection().setY(0);
            Vector v = victim.getLocation().getDirection().setY(0);
            if (a.lengthSquared() == 0 || v.lengthSquared() == 0) return;
            if (a.normalize().dot(v.normalize()) <= 0.5) return;
            boolean unaware = victim instanceof Mob mob && mob.getTarget() != p;
            e.setDamage(e.getDamage() * (unaware ? 1.5 : 1.35));
            victim.getWorld().spawnParticle(Particle.CRIT, victim.getLocation().add(0, 1, 0), 12, 0.3, 0.4, 0.3, 0.1);
        });
    }
}
