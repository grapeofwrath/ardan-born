package dev.grapeofwrath.ardanborn.heritage.powers.warrior;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.jetbrains.annotations.Nullable;

/** Warrior. */
public final class Cleave extends BasePower {
    /// The mob being cleaved right now and the damage it is to take, or null.
    private static @Nullable LivingEntity cleaved;
    private static double splash;
    /// How many mobs beside the target the stroke reaches.
    private static final int TARGETS = 2;

    public Cleave() {
        super("cleave", "Cleave",
                "The stroke of your sword or axe does not end with one foe: two hostile mobs beside your target take half the damage.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDamageByEntityEvent.class, EventPriority.MONITOR, true,
                e -> cleaved == null ? Powers.meleeBy(e) : null, (p, e) -> {
                    if (!(e.getEntity() instanceof LivingEntity victim)) return;
                    String weapon = p.getInventory().getItemInMainHand().getType().name();
                    if (!weapon.endsWith("_SWORD") && !weapon.endsWith("_AXE")) return;
                    int left = TARGETS;
                    for (Entity near : victim.getNearbyEntities(2.5, 1.5, 2.5)) {
                        if (left == 0) break;
                        if (near instanceof Monster other && other != victim) {
                            left--;
                            cleaved = other;
                            splash = e.getFinalDamage() * (NightWatch.active(p) ? 1.0 : 0.5);
                            try {
                                other.damage(splash, p);
                            } finally {
                                cleaved = null;
                            }
                        }
                    }
                });
        // The splash already has the first hit's bonuses in it, so undo any that were added again.
        hooks.always(EntityDamageByEntityEvent.class, EventPriority.HIGHEST, true, e -> {
            if (cleaved != null && e.getEntity().equals(cleaved) && Powers.isMelee(e)) e.setDamage(splash);
        });
    }
}
