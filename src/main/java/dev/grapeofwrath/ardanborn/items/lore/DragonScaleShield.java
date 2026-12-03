package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.armor.CustomItems;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/// A shield faced with a scale of a slain dragon. Arrows it turns fly back at the one who shot them, and
/// fire and blasts wear it less.
public final class DragonScaleShield extends LoreItem {
    private static final double ARROW_SPEED = 1.6;
    private static final Set<EntityDamageEvent.DamageCause> HARSH = EnumSet.of(
            EntityDamageEvent.DamageCause.ENTITY_EXPLOSION, EntityDamageEvent.DamageCause.BLOCK_EXPLOSION,
            EntityDamageEvent.DamageCause.FIRE, EntityDamageEvent.DamageCause.FIRE_TICK,
            EntityDamageEvent.DamageCause.LAVA);

    public DragonScaleShield() {
        super("dragon_scale_shield", "Dragon-scale Shield", TextColor.color(0x7A4FA0), ItemRarity.EPIC,
                Material.SHIELD, null, 1);
    }

    @Override
    protected List<String> flavor() {
        return List.of("No blade nor shaft could pierce", "the hide of the dragons of old.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Arrows it turns fly back at", "the shooter; fire and blasts", "wear it less");
    }

    @Override
    protected void finish(ItemStack item) {
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    @Override
    protected void setUp(Plugin plugin) {
        LoreLoot.mob(EntityType.ENDER_DRAGON, this::create, 0.10);
        LoreLoot.chest(LoreLoot.table("chests/bastion_treasure"), this::create, 0.005);
    }

    private boolean blocksWith(Player player) {
        if (!player.isBlocking() || !enabled()) return false;
        return is(player.getInventory().getItemInMainHand()) || is(player.getInventory().getItemInOffHand());
    }

    /// An arrow caught on the shield is sent back along the way it came, at the one who loosed it.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onArrow(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getDamager() instanceof AbstractArrow arrow)
                || arrow instanceof Trident || !blocksWith(player)) return;
        if (event.getDamage(EntityDamageEvent.DamageModifier.BLOCKING) == 0) return; // it wasn't blocked
        if (!(arrow.getShooter() instanceof LivingEntity shooter) || shooter.equals(player)) return;
        Vector toward = shooter.getEyeLocation().toVector().subtract(player.getEyeLocation().toVector());
        if (toward.lengthSquared() < 1) return;
        Vector velocity = toward.normalize().multiply(ARROW_SPEED);
        Arrow back = player.launchProjectile(Arrow.class, velocity);
        back.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        back.setDamage(arrow.getDamage());
        arrow.remove();
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1f, 1.4f);
    }

    /// Fire and blasts take half the wear they would.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWear(PlayerItemDamageEvent event) {
        if (!is(event.getItem())) return;
        EntityDamageEvent last = event.getPlayer().getLastDamageCause();
        if (last != null && HARSH.contains(last.getCause())) {
            event.setDamage(Math.max(1, event.getDamage() / 2));
        }
    }

    /// Race templates can't be set upon it.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSmith(PrepareSmithingEvent event) {
        if (is(event.getInventory().getInputEquipment()) && CustomItems.isCustom(event.getInventory().getInputTemplate())) {
            event.setResult(null);
        }
    }
}
