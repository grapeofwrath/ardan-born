package dev.grapeofwrath.ardanborn.heritage.powers.silvan;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/// Silvan Elves: the archers of the Elvenking gathered their arrows again after the hunt.
///
/// Only an arrow that could be picked up is returned, so arrows from Infinity, a Ranger's Endless Quiver or a
/// crossbow's Multishot are never gained. A returned arrow can't be picked up again: a Piercing arrow flies on,
/// but comes back at most once.
public final class ElvenkingsArrows extends BasePower {
    public static final String ID = "elvenkings_arrows";
    private static final double CHANCE = 0.25;

    public ElvenkingsArrows() {
        super(ID, "Elvenking's Arrows",
                "The archers of the Elvenking were sparing of their shafts, and gathered them again after the hunt. An arrow of yours that strikes a creature has a 25% chance to return to your inventory.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDamageByEntityEvent.class, EventPriority.MONITOR, true,
                e -> e.getDamager() instanceof AbstractArrow arrow && !(arrow instanceof Trident)
                        && arrow.getShooter() instanceof Player p ? p : null,
                (p, e) -> {
                    if (!(e.getEntity() instanceof LivingEntity) || e.getEntity() instanceof Player
                            || e.getEntity() instanceof ArmorStand) return;
                    AbstractArrow arrow = (AbstractArrow) e.getDamager();
                    if (arrow.getPickupStatus() != AbstractArrow.PickupStatus.ALLOWED) return;
                    if (ThreadLocalRandom.current().nextDouble() >= CHANCE) return;
                    arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
                    ItemStack back = arrow.getItemStack().asOne();
                    p.getScheduler().run(Effects.plugin(), _ -> p.give(List.of(back)), null);
                });
    }
}
