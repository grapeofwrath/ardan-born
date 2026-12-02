package dev.grapeofwrath.ardanborn.heritage.powers.dwarf;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.damage.DamageType;
import org.bukkit.event.entity.EntityDamageEvent;

import java.util.EnumSet;
import java.util.Set;

/** Dwarves: hardened against fire. */
public final class ForgeHardened extends BasePower {
    private static final Set<EntityDamageEvent.DamageCause> FIRE_CAUSES = EnumSet.of(
            EntityDamageEvent.DamageCause.FIRE,
            EntityDamageEvent.DamageCause.FIRE_TICK,
            EntityDamageEvent.DamageCause.LAVA);

    public ForgeHardened() {
        super("forge_hardened", "Forge-hardened",
                "Long years beside the forge have made you hard, and fire, lava and hot floors deal you 40% less damage.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDamageEvent.class, Powers::self, (_, e) -> {
            // Magma blocks: Paper gives their damage the cause CONTACT.
            if (FIRE_CAUSES.contains(e.getCause()) || DamageType.HOT_FLOOR.equals(e.getDamageSource().getDamageType())) {
                e.setDamage(e.getDamage() * 0.6);
            }
        });
    }
}
