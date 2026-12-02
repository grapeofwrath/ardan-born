package dev.grapeofwrath.ardanborn.heritage.powers.beastfriend;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Beastfriend: Huan, the hound of Valinor, who fought beside Beren and Lúthien. */
public final class CallOfHuan extends BasePower {
    private static final NamespacedKey HUAN = Keys.key("huan");
    private static final long STAY_TICKS = 1200; // 60 seconds
    private static final long COOLDOWN_MS = 180_000;
    /// Each owner's Huan, so he can be sent away when they leave, die or call him again.
    private static final Map<UUID, Wolf> SUMMONED = new HashMap<>();
    private final Cooldown cooldown = Cooldown.forPower("Call of Huan");

    public CallOfHuan() {
        super("call_of_huan", "Call of Huan",
                "Hold a bone and right-click, and Huan the hound of Valinor shall hear you. For 60 seconds he fights at your side, and after his summoning 3 minutes must pass ere he will come again.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerInteractEvent.class,
                e -> e.getHand() == EquipmentSlot.HAND && Powers.isRightClick(e.getAction())
                        && e.getItem() != null && e.getItem().getType() == Material.BONE ? e.getPlayer() : null,
                (p, e) -> {
                    e.setCancelled(true);
                    if (cooldown.tryUse(p, COOLDOWN_MS)) summon(p);
                });
        hooks.always(PlayerQuitEvent.class, e -> dismiss(e.getPlayer().getUniqueId()));
        hooks.always(PlayerDeathEvent.class, e -> dismiss(e.getEntity().getUniqueId()));
        hooks.always(EntityDeathEvent.class, e -> {
            if (!isHuan(e.getEntity())) return;
            e.getDrops().clear();
            e.setDroppedExp(0);
            SUMMONED.values().remove(e.getEntity());
        });
        hooks.always(EntityBreedEvent.class, org.bukkit.event.EventPriority.NORMAL, true, e -> {
            if (isHuan(e.getMother()) || isHuan(e.getFather())) e.setCancelled(true);
        });
        // No feeding, breeding or dyeing him; an empty hand still tells him to sit or stand.
        hooks.always(PlayerInteractEntityEvent.class, org.bukkit.event.EventPriority.NORMAL, true, e -> {
            if (isHuan(e.getRightClicked()) && !e.getPlayer().getInventory().getItem(e.getHand()).getType().isAir()) {
                e.setCancelled(true);
            }
        });
    }

    /// He leaves too when his caller loses the power.
    @Override
    public void lose(Player player) {
        dismiss(player.getUniqueId());
    }

    private static void summon(Player p) {
        dismiss(p.getUniqueId());
        Wolf huan = p.getWorld().spawn(p.getLocation(), Wolf.class, w -> {
            w.setTamed(true);
            w.setOwner(p);
            w.customName(Component.text("Huan", NamedTextColor.GOLD));
            w.setCustomNameVisible(true);
            w.setSoundVariant(Wolf.SoundVariant.BIG);
            setBase(w, Attribute.SCALE, 1.5);
            setBase(w, Attribute.MAX_HEALTH, 60.0);
            setBase(w, Attribute.ATTACK_DAMAGE, 8.0);
            setBase(w, Attribute.KNOCKBACK_RESISTANCE, 0.5);
            var speed = w.getAttribute(Attribute.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(speed.getBaseValue() * 1.2);
            w.setHealth(60.0);
            // Never saved with the chunk, so a restart or unload can't leave a permanent Huan.
            w.setPersistent(false);
            w.setRemoveWhenFarAway(false);
            w.getPersistentDataContainer().set(HUAN, PersistentDataType.STRING, p.getUniqueId().toString());
        });
        SUMMONED.put(p.getUniqueId(), huan);
        huan.getWorld().spawnParticle(Particle.SOUL, huan.getLocation().add(0, 0.8, 0), 30, 0.6, 0.6, 0.6, 0.02);
        huan.getWorld().playSound(huan.getLocation(), Sound.ENTITY_WOLF_BIG_GROWL, 1f, 0.8f);
        huan.getScheduler().runDelayed(Effects.plugin(), _ -> depart(huan), null, STAY_TICKS);
    }

    private static void setBase(Wolf wolf, Attribute attribute, double value) {
        var instance = wolf.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    private static boolean isHuan(Entity entity) {
        return entity instanceof Wolf && entity.getPersistentDataContainer().has(HUAN);
    }

    private static void depart(Wolf huan) {
        if (huan.isValid()) {
            huan.getWorld().spawnParticle(Particle.SOUL, huan.getLocation().add(0, 0.8, 0), 30, 0.6, 0.6, 0.6, 0.02);
            huan.remove();
        }
        SUMMONED.values().remove(huan);
    }

    private static void dismiss(UUID owner) {
        Wolf huan = SUMMONED.remove(owner);
        if (huan != null && huan.isValid()) huan.remove();
    }

    /// Called on plugin disable.
    public static void dismissAll() {
        for (Wolf huan : SUMMONED.values()) {
            if (huan.isValid()) huan.remove();
        }
        SUMMONED.clear();
    }
}
