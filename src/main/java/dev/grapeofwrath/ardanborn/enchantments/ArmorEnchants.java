package dev.grapeofwrath.ardanborn.enchantments;

import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectTypeCategory;
import org.bukkit.util.Vector;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/// The armor enchantments that answer to events: Watchful, Iron Will and Unnoticed (helmet); Reflex, Riposte and
/// Lifebond (chestplate); Enduring Stride (leggings); Swiftclimb and Stomp (boots). Bounding, Bulwark and
/// Hardihood are kept up by [EnchantTicker], and Cinderwalk is its own ([Cinderwalk]).
public final class ArmorEnchants implements Listener {
    private static final long WATCHFUL_QUIET_MS = 5_000;
    private static final long RIPOSTE_WINDOW_MS = 2_000;
    private static final double CLIMB_SPEED = 0.2;
    private static final Set<EntityTargetEvent.TargetReason> NOTICING = EnumSet.of(
            EntityTargetEvent.TargetReason.CLOSEST_PLAYER, EntityTargetEvent.TargetReason.RANDOM_TARGET);
    private static final Set<EntityExhaustionEvent.ExhaustionReason> STRIDING = EnumSet.of(
            EntityExhaustionEvent.ExhaustionReason.SPRINT, EntityExhaustionEvent.ExhaustionReason.JUMP,
            EntityExhaustionEvent.ExhaustionReason.JUMP_SPRINT);

    private record Riposte(long until, int level) {}

    private final Map<UUID, Long> heard = new HashMap<>();
    private final Map<UUID, Riposte> ripostes = new HashMap<>();
    /// True while Iron Will puts back the shortened effect, which must not be shortened again.
    private boolean shortening = false;

    // ------------------------------------------------------------------ Helmet

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNotice(EntityTargetLivingEntityEvent event) {
        if (!(event.getTarget() instanceof Player player) || !(event.getEntity() instanceof Mob mob)) return;
        if (!NOTICING.contains(event.getReason())) return;
        int unnoticed = CustomEnchant.UNNOTICED.worn(player);
        if (unnoticed <= 0) return;
        AttributeInstance follow = mob.getAttribute(Attribute.FOLLOW_RANGE);
        if (follow == null) return;
        double reach = follow.getValue() * (1 - Math.min(0.10 * unnoticed, 0.50));
        if (mob.getLocation().distanceSquared(player.getLocation()) > reach * reach) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHunted(EntityTargetLivingEntityEvent event) {
        if (!(event.getTarget() instanceof Player player) || !(event.getEntity() instanceof Mob mob)
                || !(mob instanceof Enemy) || mob.getTarget() == player) return;
        int watchful = CustomEnchant.WATCHFUL.worn(player);
        if (watchful <= 0) return;
        double range = Math.min(8.0 * watchful, 32.0);
        if (mob.getLocation().distanceSquared(player.getLocation()) > range * range) return;
        long now = System.currentTimeMillis();
        Long last = heard.get(mob.getUniqueId());
        if (last != null && now - last < WATCHFUL_QUIET_MS) return;
        heard.put(mob.getUniqueId(), now);
        if (heard.size() > 512) heard.values().removeIf(at -> now - at > WATCHFUL_QUIET_MS);
        player.playSound(mob.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.HOSTILE, 1f, 0.6f);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAffliction(EntityPotionEffectEvent event) {
        if (shortening || !(event.getEntity() instanceof Player player)) return;
        PotionEffect added = event.getNewEffect();
        if (added == null || added.isInfinite() || added.getDuration() <= 1
                || added.getType().getCategory() != PotionEffectTypeCategory.HARMFUL) return;
        if (event.getAction() != EntityPotionEffectEvent.Action.ADDED
                && event.getAction() != EntityPotionEffectEvent.Action.CHANGED) return;
        int will = CustomEnchant.IRON_WILL.worn(player);
        if (will <= 0) return;
        int shorter = Math.max(1, (int) Math.round(added.getDuration() * (1 - Math.min(0.10 * will, 0.60))));
        event.setCancelled(true);
        shortening = true;
        try {
            player.addPotionEffect(added.withDuration(shorter));
        } finally {
            shortening = false;
        }
    }

    // ------------------------------------------------------------------ Chestplate

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArrow(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getDamager() instanceof AbstractArrow arrow)
                || arrow instanceof Trident) return;
        int reflex = CustomEnchant.REFLEX.worn(player);
        if (reflex <= 0 || ThreadLocalRandom.current().nextDouble() >= Math.min(0.10 * reflex, 0.50)) return;
        event.setCancelled(true);
        // A player's arrow that couldn't be picked up (Infinity, a creative player) isn't caught as an item.
        boolean keep = !(arrow.getShooter() instanceof Player) || arrow.getPickupStatus() == AbstractArrow.PickupStatus.ALLOWED;
        if (keep) {
            ItemStack caught = arrow.getItemStack();
            caught.setAmount(1);
            for (ItemStack rest : player.getInventory().addItem(caught).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), rest);
            }
        }
        arrow.remove();
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.2f);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStruck(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player) || !Powers.isMelee(event)) return;
        int riposte = CustomEnchant.RIPOSTE.worn(player);
        if (riposte > 0) ripostes.put(player.getUniqueId(), new Riposte(System.currentTimeMillis() + RIPOSTE_WINDOW_MS, riposte));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRiposte(EntityDamageByEntityEvent event) {
        Player player = Effects.meleeAttacker(event);
        if (player == null) return;
        Riposte ready = ripostes.remove(player.getUniqueId());
        if (ready == null || ready.until() < System.currentTimeMillis()) return;
        event.setDamage(event.getDamage() * (1 + Math.min(0.10 * ready.level(), 0.60)));
        player.getWorld().spawnParticle(Particle.ENCHANTED_HIT, event.getEntity().getLocation().add(0, 1, 0), 10, 0.3, 0.4, 0.3, 0.1);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHeal(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        int lifebond = CustomEnchant.LIFEBOND.worn(player);
        if (lifebond > 0) event.setAmount(event.getAmount() * (1 + Math.min(0.08 * lifebond, 0.50)));
    }

    // ------------------------------------------------------------------ Leggings

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExhaustion(EntityExhaustionEvent event) {
        if (!(event.getEntity() instanceof Player player) || !STRIDING.contains(event.getExhaustionReason())) return;
        int stride = CustomEnchant.ENDURING_STRIDE.worn(player);
        if (stride > 0) event.setExhaustion(event.getExhaustion() * (float) (1 - Math.min(0.15 * stride, 0.75)));
    }

    // ------------------------------------------------------------------ Boots

    @EventHandler(ignoreCancelled = true)
    public void onClimb(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (to.getY() <= event.getFrom().getY()) return;
        Player player = event.getPlayer();
        if (!player.isClimbing()) return;
        int swift = CustomEnchant.SWIFTCLIMB.worn(player);
        if (swift <= 0) return;
        double up = CLIMB_SPEED * (1 + Math.min(0.25 * swift, 1.5));
        Vector velocity = player.getVelocity();
        if (velocity.getY() < up) player.setVelocity(velocity.setY(up));
    }

    /// Ignores whether something else has spared the player the fall: the ground still shakes.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onLand(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL || !(event.getEntity() instanceof Player player)) return;
        int stomp = CustomEnchant.STOMP.worn(player);
        if (stomp <= 0 || event.getDamage() < 1) return;
        double share = event.getDamage() * Math.min(0.20 * stomp, 1.0);
        for (LivingEntity near : Effects.enemiesNear(player, 2.0)) Effects.strike(near, share, player);
        player.getWorld().spawnParticle(Particle.EXPLOSION, player.getLocation(), 1);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.4f);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        ripostes.remove(event.getPlayer().getUniqueId());
    }
}
