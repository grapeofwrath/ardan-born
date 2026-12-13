package dev.grapeofwrath.ardanborn.heritage.powers.ranger;

import dev.grapeofwrath.ardanborn.adornments.Adornment;
import dev.grapeofwrath.ardanborn.adornments.Adornments;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.potion.PotionEffectType;

/** Ranger: the grey wanderers of the North, swift and unmarked. */
public final class Unseen extends BasePower {
    private static final double RANGE = 8.0;
    /// With the Elven Cloak of Lórien as well (alone, the cloak gives 8).
    private static final double CLOAKED_RANGE = 6.0;

    public Unseen() {
        super("unseen", "Unseen",
                "Grey and silent go the Rangers of the North. While you sneak you go swiftly, and no hostile creature further off than 8 blocks shall mark your passing, nor further than 6 if you wear the Elven Cloak of Lórien.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerToggleSneakEvent.class, PlayerToggleSneakEvent::getPlayer, (p, e) -> {
            if (e.isSneaking()) Powers.effect(p, PotionEffectType.SPEED, 40, 0);
        });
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

    @Override
    public void tick(Player p) {
        if (p.isSneaking()) Powers.effect(p, PotionEffectType.SPEED, 40, 0);
    }
}
