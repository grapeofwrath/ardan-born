package dev.grapeofwrath.ardanborn.armor.effects;

import dev.grapeofwrath.ardanborn.armor.ArmorTier;
import dev.grapeofwrath.ardanborn.armor.PieceEffect;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/// Boots: in woodland, falls are softened and sprinting is tireless. Silvan Elves leap higher there.
public final class BoughRunnerEffect extends PieceEffect implements Listener {
    /// In woodland, fall damage is multiplied by this.
    private static final double WOODLAND_FALL = 0.5;

    public BoughRunnerEffect(String setId) {
        super("bough_runner", "Bough-runner", setId, EquipmentSlot.FEET, PlayerHeritage.SILVAN);
    }

    @Override
    protected List<String> lines() {
        return List.of("In the woods you fall the softer, and sprint untiring", "Silvan Elves: in woodland you leap higher");
    }

    @Override
    public void tick(Player player, ArmorTier tier) {
        if (every(20) && Powers.inWoodland(player) && own(player)) {
            Effects.potion(player, PotionEffectType.JUMP_BOOST, 40, 0);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (event.getEntity() instanceof Player player && worn(player) && Powers.inWoodland(player)) {
            event.setDamage(event.getDamage() * WOODLAND_FALL);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExhaust(EntityExhaustionEvent event) {
        if (event.getExhaustionReason() != EntityExhaustionEvent.ExhaustionReason.SPRINT) return;
        if (event.getEntity() instanceof Player player && worn(player) && Powers.inWoodland(player)) {
            event.setCancelled(true);
        }
    }
}
