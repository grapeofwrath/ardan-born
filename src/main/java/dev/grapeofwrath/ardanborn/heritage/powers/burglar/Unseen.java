package dev.grapeofwrath.ardanborn.heritage.powers.burglar;

import dev.grapeofwrath.ardanborn.adornments.Adornment;
import dev.grapeofwrath.ardanborn.adornments.Adornments;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;

/** Burglar: Bilbo slipping past the trolls, the spiders and Smaug. */
public final class Unseen extends BasePower {
    private static final double RANGE = 6.0;
    /// With the Elven Cloak of Lórien as well.
    private static final double CLOAKED_RANGE = 4.0;

    public Unseen() {
        super("unseen", "Unseen",
                "While you sneak, no hostile creature further off than 6 blocks shall mark your passing, nor further than 4 if you wear the Elven Cloak of Lórien.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityTargetLivingEntityEvent.class,
                e -> e.getTarget() instanceof Player p && p.isSneaking() ? p : null, (p, e) -> {
                    if (!(e.getEntity() instanceof Monster monster)) return;
                    EntityTargetEvent.TargetReason reason = e.getReason();
                    if (reason == EntityTargetEvent.TargetReason.TARGET_ATTACKED_ENTITY
                            || reason == EntityTargetEvent.TargetReason.CUSTOM) return;
                    if (!monster.getWorld().equals(p.getWorld())) return;
                    double range = Adornments.wears(p, Adornment.ELVEN_CLOAK_OF_LORIEN) ? CLOAKED_RANGE : RANGE;
                    if (monster.getLocation().distanceSquared(p.getLocation()) > range * range) e.setCancelled(true);
                });
    }
}
