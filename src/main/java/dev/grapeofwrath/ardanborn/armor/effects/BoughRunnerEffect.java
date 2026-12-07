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
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffectType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/// Boots: falls are softened everywhere, and in woodland sprinting is tireless. Silvan Elves may sneak in the
/// air to drift down with Slow Falling, once each time they leave the ground.
public final class BoughRunnerEffect extends PieceEffect implements Listener {
    /// Fall damage is multiplied by this.
    private static final double FALL = 0.5;
    private static final int DRIFT_TICKS = 60;

    /// Who has drifted since they last stood on the ground.
    private final Set<UUID> drifted = new HashSet<>();

    public BoughRunnerEffect(String setId) {
        super("bough_runner", "Bough-runner", setId, EquipmentSlot.FEET, PlayerHeritage.SILVAN);
    }

    @Override
    protected List<String> lines() {
        return List.of("You fall the softer, and in the woods sprint untiring",
                "Silvan Elves: sneak in the air and you drift down");
    }

    @Override
    public void tick(Player player, ArmorTier tier) {
        if (standing(player)) drifted.remove(player.getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrift(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        if (!event.isSneaking() || standing(player) || player.isGliding() || player.isFlying()
                || player.isInWater() || player.isInsideVehicle() || !worn(player) || !own(player)) return;
        if (!drifted.add(player.getUniqueId())) return;
        Effects.potion(player, PotionEffectType.SLOW_FALLING, DRIFT_TICKS, 0);
    }

    /// On something solid: judged by the block underfoot, not by what the client says.
    private static boolean standing(Player player) {
        return !player.getLocation().subtract(0, 0.05, 0).getBlock().isPassable();
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (event.getEntity() instanceof Player player && worn(player)) {
            event.setDamage(event.getDamage() * FALL);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExhaust(EntityExhaustionEvent event) {
        if (event.getExhaustionReason() != EntityExhaustionEvent.ExhaustionReason.SPRINT) return;
        if (event.getEntity() instanceof Player player && worn(player) && Powers.inWoodland(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        drifted.remove(event.getPlayer().getUniqueId());
    }
}
