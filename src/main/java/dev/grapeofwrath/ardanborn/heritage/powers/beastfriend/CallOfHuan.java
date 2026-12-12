package dev.grapeofwrath.ardanborn.heritage.powers.beastfriend;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.Notices;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Beastfriend: Huan, the hound of Valinor, who fought beside Beren and Lúthien. */
public final class CallOfHuan extends BasePower {
    private static final NamespacedKey HUAN = Keys.key("huan");
    private static final long STAY_TICKS = 6000; // 5 minutes
    private static final long COOLDOWN_MS = 180_000;
    /// How far his rider may point him at a foe, and how near the foe must be to him.
    private static final int BITE_REACH = 5;
    /// Ticks between his bites while ridden.
    private static final int BITE_TICKS = 15;
    /// The tick of each Huan's last bite while ridden.
    private static final Map<UUID, Integer> LAST_BITE = new HashMap<>();
    /// Each owner's Huan, so he can be sent away when they leave, die or call him again.
    private static final Map<UUID, Wolf> SUMMONED = new HashMap<>();
    /// Starts when he leaves, not when he is called.
    private static final Cooldown COOLDOWN = Cooldown.forPower("Call of Huan");

    public CallOfHuan() {
        super("call_of_huan", "Call of Huan",
                "Hold a bone and right-click, and Huan the hound of Valinor shall hear you, and for 5 minutes he fights at your side. Where wolves may be ridden he will bear you also, and bite whatever you strike from his back; and after he departs 3 minutes must pass ere he will come again.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerInteractEvent.class,
                e -> e.getHand() == EquipmentSlot.HAND && Powers.isRightClick(e.getAction())
                        && e.getItem() != null && e.getItem().getType() == Material.BONE ? e.getPlayer() : null,
                (p, e) -> {
                    e.setCancelled(true);
                    Wolf huan = SUMMONED.get(p.getUniqueId());
                    if (huan != null && huan.isValid()) {
                        Notices.actionBar(p, Component.text("Huan is already at your side.", NamedTextColor.GRAY));
                        return;
                    }
                    // Gone some other way (his chunk was unloaded): that is his leaving.
                    if (huan != null) leave(p.getUniqueId(), huan);
                    if (COOLDOWN.remaining(p) > 0) {
                        COOLDOWN.tryUse(p, COOLDOWN_MS); // shows the time left
                        return;
                    }
                    summon(p);
                });
        // Ridden (Purpur's wolf riding), he bites what his rider strikes or swings at.
        hooks.on(PlayerInteractEvent.class,
                e -> e.getHand() == EquipmentSlot.HAND
                        && (e.getAction() == Action.LEFT_CLICK_AIR || e.getAction() == Action.LEFT_CLICK_BLOCK)
                        && isHuan(e.getPlayer().getVehicle()) ? e.getPlayer() : null,
                (p, e) -> bite(p, p.getTargetEntity(BITE_REACH)));
        hooks.on(EntityDamageByEntityEvent.class, EventPriority.MONITOR, true,
                e -> e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK && e.getDamager() instanceof Player p
                        && isHuan(p.getVehicle()) ? p : null,
                (p, e) -> bite(p, e.getEntity()));
        hooks.always(PlayerQuitEvent.class, e -> dismiss(e.getPlayer().getUniqueId()));
        hooks.always(PlayerDeathEvent.class, e -> dismiss(e.getEntity().getUniqueId()));
        hooks.always(EntityDeathEvent.class, e -> {
            if (!isHuan(e.getEntity())) return;
            e.getDrops().clear();
            e.setDroppedExp(0);
            Wolf huan = (Wolf) e.getEntity();
            SUMMONED.entrySet().stream().filter(entry -> entry.getValue() == huan).findFirst()
                    .ifPresent(entry -> leave(entry.getKey(), huan));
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

    /// His rider points him at a foe, and he bites it, once in each `BITE_TICKS`. Never his rider, nor their
    /// own beasts.
    private static void bite(Player rider, @Nullable Entity target) {
        if (!(rider.getVehicle() instanceof Wolf huan) || !(target instanceof LivingEntity foe)) return;
        if (foe == rider || foe == huan || !foe.isValid() || foe.isDead()) return;
        if (foe instanceof Tameable pet && rider.getUniqueId().equals(pet.getOwnerUniqueId())) return;
        if (huan.getLocation().distanceSquared(foe.getLocation()) > BITE_REACH * BITE_REACH) return;
        int now = Bukkit.getCurrentTick();
        Integer last = LAST_BITE.get(huan.getUniqueId());
        if (last != null && now - last < BITE_TICKS) return;
        LAST_BITE.put(huan.getUniqueId(), now);
        // Next tick, so his bite is not dealt inside his rider's own blow.
        huan.getScheduler().run(Effects.plugin(), _ -> bite(huan, foe), null);
    }

    /// He bites once the foe can be hurt anew, so a blow just landed does not swallow his bite.
    private static void bite(Wolf huan, LivingEntity foe) {
        if (!huan.isValid() || !foe.isValid() || foe.isDead()) return;
        int wait = foe.getNoDamageTicks() - foe.getMaximumNoDamageTicks() / 2;
        if (wait > 0) {
            huan.getScheduler().runDelayed(Effects.plugin(), _ -> bite(huan, foe), null, wait);
            return;
        }
        huan.attack(foe);
    }

    private static void setBase(Wolf wolf, Attribute attribute, double value) {
        var instance = wolf.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    private static boolean isHuan(@Nullable Entity entity) {
        return entity instanceof Wolf && entity.getPersistentDataContainer().has(HUAN);
    }

    /// His time is up. Not if he has already left, or been called anew since.
    private static void depart(Wolf huan) {
        SUMMONED.entrySet().stream().filter(entry -> entry.getValue() == huan).findFirst().ifPresent(entry -> {
            if (huan.isValid()) {
                huan.getWorld().spawnParticle(Particle.SOUL, huan.getLocation().add(0, 0.8, 0), 30, 0.6, 0.6, 0.6, 0.02);
                huan.remove();
            }
            leave(entry.getKey(), huan);
        });
    }

    /// His caller died, logged out or lost the power.
    private static void dismiss(UUID owner) {
        Wolf huan = SUMMONED.get(owner);
        if (huan == null) return;
        if (huan.isValid()) huan.remove();
        leave(owner, huan);
    }

    /// He is gone, so his caller's cooldown begins.
    private static void leave(UUID owner, Wolf huan) {
        SUMMONED.remove(owner, huan);
        LAST_BITE.remove(huan.getUniqueId());
        Player caller = Bukkit.getPlayer(owner);
        if (caller != null) COOLDOWN.tryUseQuiet(caller, COOLDOWN_MS);
    }

    /// Called on plugin disable.
    public static void dismissAll() {
        for (Wolf huan : SUMMONED.values()) {
            if (huan.isValid()) huan.remove();
        }
        SUMMONED.clear();
        LAST_BITE.clear();
    }
}
