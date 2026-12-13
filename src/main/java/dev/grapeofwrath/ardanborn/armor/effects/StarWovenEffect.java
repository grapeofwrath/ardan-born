package dev.grapeofwrath.ardanborn.armor.effects;

import dev.grapeofwrath.ardanborn.armor.PieceEffect;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.List;

/// Chestplate: the night sky guards you. For Peredhil, anywhere at night.
public final class StarWovenEffect extends PieceEffect implements Listener {
    public StarWovenEffect(String setId) {
        super("star_woven", "Star-woven", setId, EquipmentSlot.CHEST, PlayerHeritage.PEREDHIL);
    }

    @Override
    protected List<String> lines() {
        return List.of("Hardier beneath the open night sky", "Peredhil: by night anywhere");
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !Powers.isNight(player.getWorld())) return;
        if (Effects.UNSTOPPABLE.contains(event.getCause()) || !worn(player)) return;
        if (player.getLocation().getBlock().getLightFromSky() < 15 && !own(player)) return;
        event.setDamage(event.getDamage() * ItemPower.reduction(id, 0.12));
    }
}
