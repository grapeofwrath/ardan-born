package dev.grapeofwrath.ardanborn.enchantments;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/// Harpoon, Skewer, Deep-drag, Pearl-diver and Tidegate: the enchantments of a trident. A thrown trident carries
/// its item, so its levels are read from that.
public final class TridentEnchants implements Listener {
    private static final NamespacedKey SKEWER_LEFT = Keys.key("enchant_skewer_left");
    private static final NamespacedKey TIDEGATE = Keys.key("enchant_tidegate");
    private static final NamespacedKey DEEP_DRAG = Keys.key("enchant_deep_drag");
    private static final Set<EntityType> SEA_CREATURES = EnumSet.of(EntityType.GUARDIAN, EntityType.ELDER_GUARDIAN,
            EntityType.DROWNED, EntityType.SQUID, EntityType.GLOW_SQUID, EntityType.COD, EntityType.SALMON,
            EntityType.PUFFERFISH, EntityType.TROPICAL_FISH);

    /// What each thrown trident has already struck on its way through (Skewer).
    private final Map<UUID, Set<UUID>> struck = new HashMap<>();
    private final Map<UUID, Long> draggedUntil = new HashMap<>();
    private final Cooldown tidegate = new Cooldown();

    // ------------------------------------------------------------------ Throwing

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onThrow(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof Trident trident) || !(trident.getShooter() instanceof Player player)) return;
        ItemStack item = trident.getItemStack();
        var data = trident.getPersistentDataContainer();
        int skewer = Math.min(CustomEnchant.SKEWER.on(item), 6);
        if (skewer > 0) data.set(SKEWER_LEFT, PersistentDataType.INTEGER, skewer);
        int gate = CustomEnchant.TIDEGATE.on(item);
        if (gate > 0 && player.isSneaking() && tidegate.tryUse(player, Math.max(8_000L, 20_000L - 4_000L * gate))) {
            data.set(TIDEGATE, PersistentDataType.BOOLEAN, true);
        }
    }

    // ------------------------------------------------------------------ Skewer

    /// Early, so a creature passed through is never struck by vanilla too.
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPass(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Trident trident) || !(event.getHitEntity() instanceof LivingEntity victim)
                || !(trident.getShooter() instanceof Player thrower) || victim == thrower) return;
        var data = trident.getPersistentDataContainer();
        Set<UUID> hit = struck.get(trident.getUniqueId());
        if (hit != null && hit.contains(victim.getUniqueId())) {
            event.setCancelled(true); // already struck on the way through
            return;
        }
        int left = data.getOrDefault(SKEWER_LEFT, PersistentDataType.INTEGER, 0);
        if (left <= 0) return;
        event.setCancelled(true);
        data.set(SKEWER_LEFT, PersistentDataType.INTEGER, left - 1);
        struck.computeIfAbsent(trident.getUniqueId(), _ -> new HashSet<>()).add(victim.getUniqueId());
        // As vanilla's blow: the trident's own damage, and Impaling's 2.5 a level against creatures of the sea.
        double damage = trident.getDamage();
        if (Tag.ENTITY_TYPES_SENSITIVE_TO_IMPALING.isTagged(victim.getType())) {
            damage += 2.5 * trident.getItemStack().getEnchantmentLevel(Enchantment.IMPALING);
        }
        victim.damage(damage, DamageSource.builder(DamageType.TRIDENT).withDirectEntity(trident).withCausingEntity(thrower).build());
    }

    @EventHandler
    public void onGone(EntityRemoveEvent event) {
        if (event.getEntity() instanceof Trident) struck.remove(event.getEntity().getUniqueId());
    }

    // ------------------------------------------------------------------ Harpoon, Deep-drag

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStrike(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Trident trident) || !(trident.getShooter() instanceof Player thrower)
                || !(event.getEntity() instanceof LivingEntity victim) || victim == thrower) return;
        ItemStack item = trident.getItemStack();

        int harpoon = CustomEnchant.HARPOON.on(item);
        if (harpoon > 0 && !(victim instanceof Boss)) {
            double reach = Math.min(3.0 * harpoon, 8.0);
            victim.getScheduler().run(Effects.plugin(), _ -> haul(victim, thrower, reach), null);
        }

        int drag = CustomEnchant.DEEP_DRAG.on(item);
        if (drag > 0) dragDown(victim, Math.min(20 * drag, 100));
    }

    /// Draws a creature toward the thrower, as far as `reach` blocks but never onto them.
    private static void haul(LivingEntity victim, Player thrower, double reach) {
        if (!victim.isValid() || !thrower.isOnline() || victim.getWorld() != thrower.getWorld()) return;
        Vector toward = thrower.getLocation().toVector().subtract(victim.getLocation().toVector());
        double distance = Math.min(reach, toward.length() - 1.5);
        if (distance <= 0) return;
        Vector flat = toward.setY(0);
        if (flat.lengthSquared() < 1.0e-4) return;
        victim.setVelocity(flat.normalize().multiply(0.11 * distance + 0.15).setY(0.25 + 0.02 * distance));
    }

    /// Slowness II, no jumping, and in water no rising, for a while.
    private void dragDown(LivingEntity victim, int ticks) {
        Powers.effect(victim, PotionEffectType.SLOWNESS, ticks, 1);
        long until = victim.getWorld().getGameTime() + ticks;
        Long current = draggedUntil.get(victim.getUniqueId());
        if (current != null && current >= until) return;
        boolean already = current != null;
        draggedUntil.put(victim.getUniqueId(), until);
        AttributeInstance jump = victim.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump != null && jump.getModifier(DEEP_DRAG) == null) {
            jump.addTransientModifier(new AttributeModifier(DEEP_DRAG, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
        if (already) return; // the running task carries on until the new end
        UUID id = victim.getUniqueId();
        victim.getScheduler().runAtFixedRate(Effects.plugin(), task -> {
            Long end = draggedUntil.get(id);
            if (!victim.isValid() || end == null || victim.getWorld().getGameTime() >= end) {
                draggedUntil.remove(id);
                AttributeInstance j = victim.getAttribute(Attribute.JUMP_STRENGTH);
                if (j != null) j.removeModifier(DEEP_DRAG);
                task.cancel();
                return;
            }
            if (victim.isInWater()) {
                Vector v = victim.getVelocity();
                if (v.getY() > -0.08) victim.setVelocity(v.setY(-0.08));
            }
        }, () -> draggedUntil.remove(id), 1, 1);
    }

    // ------------------------------------------------------------------ Pearl-diver

    @EventHandler(priority = EventPriority.HIGH)
    public void onSeaKill(EntityDeathEvent event) {
        if (!SEA_CREATURES.contains(event.getEntityType())) return;
        int diver = CustomEnchant.PEARL_DIVER.on(weapon(event));
        if (diver <= 0) return;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (random.nextDouble() < Math.min(0.10 * diver, 0.50)) {
            event.getDrops().add(ItemStack.of(random.nextBoolean() ? Material.PRISMARINE_SHARD : Material.PRISMARINE_CRYSTALS));
        }
        if (random.nextDouble() < Math.min(0.01 * diver, 0.05)) event.getDrops().add(ItemStack.of(Material.NAUTILUS_SHELL));
    }

    /// The trident that slew a creature: thrown, or in the killer's hand.
    private static @Nullable ItemStack weapon(EntityDeathEvent event) {
        Entity direct = event.getDamageSource().getDirectEntity();
        if (direct instanceof Trident trident) return trident.getItemStack();
        Player killer = event.getEntity().getKiller();
        if (killer == null) return null;
        ItemStack held = killer.getInventory().getItemInMainHand();
        return held.getType() == Material.TRIDENT ? held : null;
    }

    // ------------------------------------------------------------------ Tidegate

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLand(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Trident trident) || !(trident.getShooter() instanceof Player thrower)) return;
        var data = trident.getPersistentDataContainer();
        if (!data.has(TIDEGATE)) return;
        data.remove(TIDEGATE); // once, not again on the way back
        if (!thrower.isOnline() || thrower.getWorld() != trident.getWorld()) return;
        Location to;
        if (event.getHitEntity() != null) {
            to = event.getHitEntity().getLocation();
        } else {
            to = trident.getLocation();
            if (event.getHitBlockFace() != null) to.add(event.getHitBlockFace().getDirection().multiply(0.3));
        }
        to.setYaw(thrower.getLocation().getYaw());
        to.setPitch(thrower.getLocation().getPitch());
        Location from = thrower.getLocation();
        thrower.teleport(to, PlayerTeleportEvent.TeleportCause.PLUGIN);
        thrower.setFallDistance(0);
        from.getWorld().playSound(from, Sound.ENTITY_PLAYER_SPLASH, 0.6f, 1.2f);
        to.getWorld().playSound(to, Sound.ITEM_TRIDENT_RIPTIDE_1, 0.8f, 1.2f);
    }
}
