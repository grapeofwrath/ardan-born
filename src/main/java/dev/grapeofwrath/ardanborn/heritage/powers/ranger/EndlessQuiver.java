package dev.grapeofwrath.ardanborn.heritage.powers.ranger;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.items.Effects;
import io.papermc.paper.event.entity.EntityLoadCrossbowEvent;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/// Ranger: the Rangers of the North went long in the wild and were never without an arrow.
///
/// A bow has already taken its arrow when it is shot, so the arrow is given back; a crossbow takes its arrows as
/// it is loaded, so there they are simply not taken. As with Infinity, the arrow that flies can't be picked up
/// again, so none are gained.
public final class EndlessQuiver extends BasePower {
    public EndlessQuiver() {
        super("endless_quiver", "Endless Quiver",
                "The Rangers went long years in the wild, and their quivers were never empty. The arrows you shoot are not used up, though they be tipped or spectral.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityShootBowEvent.class, e -> e.getEntity() instanceof Player p ? p : null, (p, e) -> {
            if (e.getProjectile() instanceof AbstractArrow arrow) {
                arrow.setPickupStatus(AbstractArrow.PickupStatus.CREATIVE_ONLY);
            }
            ItemStack bow = e.getBow();
            ItemStack used = e.getConsumable();
            if (bow == null || bow.getType() != Material.BOW || used == null || used.isEmpty()) return;
            if (p.getGameMode() == GameMode.CREATIVE) return;
            // Infinity already spares a plain arrow.
            if (used.getType() == Material.ARROW && bow.containsEnchantment(Enchantment.INFINITY)) return;
            ItemStack back = used.asOne();
            p.getScheduler().run(Effects.plugin(), _ -> p.give(List.of(back)), null);
        });
        hooks.onActive(EntityLoadCrossbowEvent.class, e -> e.getEntity() instanceof Player p ? p : null,
                (_, e) -> e.setConsumeItem(false));
    }
}
