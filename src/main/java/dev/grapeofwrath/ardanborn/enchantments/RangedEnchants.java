package dev.grapeofwrath.ardanborn.enchantments;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.SpectralArrow;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

import java.util.Comparator;
import java.util.List;

/// Far-flight, Splintering, Pinning, Ricochet and Steady Hand: the enchantments of a bow or crossbow. What the
/// arrow does when it lands is written on the arrow as it is loosed.
public final class RangedEnchants implements Listener {
    private static final NamespacedKey SPLINTERING = Keys.key("enchant_splintering");
    private static final NamespacedKey PINNING = Keys.key("enchant_pinning");
    private static final NamespacedKey RICOCHET = Keys.key("enchant_ricochet");
    private static final double SPLINTER_RANGE = 4;
    /// Below this (the cosine of the angle to the face's normal), a hit glances: 60° or less to the face.
    private static final double GLANCING = Math.cos(Math.toRadians(30));
    /// How much of its speed an arrow keeps through a bounce.
    private static final double BOUNCE_SPEED = 0.75;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player) || !(event.getProjectile() instanceof AbstractArrow arrow)) return;
        ItemStack bow = event.getBow();
        Vector velocity = arrow.getVelocity();

        int steady = CustomEnchant.STEADY_HAND.on(bow);
        float force = event.getForce();
        if (steady > 0 && bow != null && bow.getType() == Material.BOW && force > 0 && force < 1) {
            double drawn = Math.min(1.0, force * (1 + 0.2 * steady));
            velocity.multiply(drawn / force);
            if (drawn >= 1.0) arrow.setCritical(true);
        }

        int far = CustomEnchant.FAR_FLIGHT.on(bow);
        if (far > 0) {
            // Faster, so farther and flatter; arrow damage grows with speed, so it is taken back down.
            double faster = 1 + Math.min(0.15 * far, 0.75);
            velocity.multiply(faster);
            arrow.setDamage(arrow.getDamage() / faster);
        }
        arrow.setVelocity(velocity);

        PersistentDataContainer data = arrow.getPersistentDataContainer();
        mark(data, SPLINTERING, CustomEnchant.SPLINTERING.on(bow));
        mark(data, PINNING, CustomEnchant.PINNING.on(bow));
        mark(data, RICOCHET, Math.min(CustomEnchant.RICOCHET.on(bow), 5));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onArrowHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof AbstractArrow arrow) || !(arrow.getShooter() instanceof Player shooter)
                || !(event.getEntity() instanceof LivingEntity victim)) return;
        PersistentDataContainer data = arrow.getPersistentDataContainer();

        int pinning = data.getOrDefault(PINNING, PersistentDataType.INTEGER, 0);
        if (pinning > 0) Hold.hold(victim, Math.min(10 * pinning, 60));

        int splintering = data.getOrDefault(SPLINTERING, PersistentDataType.INTEGER, 0);
        if (splintering > 0) {
            double share = event.getFinalDamage() / 3;
            List<LivingEntity> near = Effects.enemiesNear(victim, SPLINTER_RANGE).stream()
                    .filter(other -> other != victim)
                    .sorted(Comparator.comparingDouble(other -> other.getLocation().distanceSquared(victim.getLocation())))
                    .limit(Math.min(splintering, 6))
                    .toList();
            for (LivingEntity other : near) Effects.strike(other, share, shooter);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow) || event.getHitBlock() == null) return;
        BlockFace face = event.getHitBlockFace();
        int bounces = arrow.getPersistentDataContainer().getOrDefault(RICOCHET, PersistentDataType.INTEGER, 0);
        if (bounces <= 0 || face == null || !(arrow instanceof Arrow || arrow instanceof SpectralArrow)) return;
        Vector velocity = arrow.getVelocity();
        if (velocity.lengthSquared() < 0.04) return;
        Vector normal = face.getDirection();
        double along = velocity.clone().normalize().dot(normal);
        if (Math.abs(along) >= GLANCING) return;

        Vector bounced = velocity.clone().subtract(normal.clone().multiply(2 * velocity.dot(normal))).multiply(BOUNCE_SPEED);
        Location from = arrow.getLocation().add(normal.clone().multiply(0.15));
        Class<? extends AbstractArrow> kind = arrow instanceof SpectralArrow ? SpectralArrow.class : Arrow.class;
        AbstractArrow next = arrow.getWorld().spawnArrow(from, bounced, (float) bounced.length(), 0, kind);
        next.setShooter(arrow.getShooter());
        next.setDamage(arrow.getDamage());
        next.setCritical(arrow.isCritical());
        next.setPickupStatus(arrow.getPickupStatus());
        next.setPierceLevel(arrow.getPierceLevel());
        next.setFireTicks(arrow.getFireTicks());
        next.setItemStack(arrow.getItemStack());
        if (arrow.getWeapon() != null) next.setWeapon(arrow.getWeapon());
        if (arrow instanceof Arrow tipped && next instanceof Arrow copy) {
            if (tipped.getBasePotionType() != null) copy.setBasePotionType(tipped.getBasePotionType());
            for (PotionEffect effect : tipped.getCustomEffects()) copy.addCustomEffect(effect, true);
        }
        PersistentDataContainer source = arrow.getPersistentDataContainer();
        PersistentDataContainer to = next.getPersistentDataContainer();
        mark(to, SPLINTERING, source.getOrDefault(SPLINTERING, PersistentDataType.INTEGER, 0));
        mark(to, PINNING, source.getOrDefault(PINNING, PersistentDataType.INTEGER, 0));
        mark(to, RICOCHET, bounces - 1);

        arrow.getWorld().playSound(from, Sound.BLOCK_CHAIN_HIT, 0.6f, 1.6f);
        event.setCancelled(true);
        arrow.remove();
    }

    private static void mark(PersistentDataContainer data, NamespacedKey key, int level) {
        if (level > 0) data.set(key, PersistentDataType.INTEGER, level);
    }
}
