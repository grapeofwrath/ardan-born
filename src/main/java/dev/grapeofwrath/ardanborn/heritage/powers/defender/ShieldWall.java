package dev.grapeofwrath.ardanborn.heritage.powers.defender;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;

import java.util.EnumSet;
import java.util.Set;

/** Defender. */
public final class ShieldWall extends BasePower {
    private static final String ID = "shield_wall";
    /** Damage no power softens. */
    public static final Set<EntityDamageEvent.DamageCause> IGNORED = EnumSet.of(
            EntityDamageEvent.DamageCause.VOID,
            EntityDamageEvent.DamageCause.SUICIDE,
            EntityDamageEvent.DamageCause.KILL,
            EntityDamageEvent.DamageCause.CUSTOM);

    public ShieldWall() {
        super(ID, "Shield Wall",
                "While you hold a shield you take 15% less damage, and allies within 5 blocks of you take 10% less.");
    }

    /// Also shields other players, so it checks for Defenders itself.
    @Override
    public void hooks(Hooks hooks) {
        hooks.always(EntityDamageEvent.class, e -> {
            if (!(e.getEntity() instanceof Player victim) || IGNORED.contains(e.getCause())) return;
            if (PlayerHeritage.has(victim, ID) && Powers.holdsShield(victim)) {
                e.setDamage(e.getDamage() * 0.85);
                return;
            }
            for (Entity near : victim.getNearbyEntities(5, 3, 5)) {
                if (near instanceof Player defender && PlayerHeritage.has(defender, ID) && Powers.holdsShield(defender)) {
                    e.setDamage(e.getDamage() * 0.9);
                    return;
                }
            }
        });
    }
}
