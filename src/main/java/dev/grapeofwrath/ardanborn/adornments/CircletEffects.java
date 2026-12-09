package dev.grapeofwrath.ardanborn.adornments;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.items.Buffs;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Raider;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerBedLeaveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/// What the circlets do.
final class CircletEffects implements Listener {
    private static final double NIGHT_SPEED = 0.1;
    private static final double NIGHT_FALL = 0.5;
    private static final NamespacedKey ELWING_KEY = Keys.key("elwing_speed");
    private static final double RAIDER_BONUS = 0.2;
    private static final double IDRIL_RANGE = 16;
    private static final int IDRIL_TICKS = 60;
    private static final double LONGER_POTIONS = 0.25;
    private static final double LESS_UNDERGROUND = 0.15;
    private static final int ARWEN_TICKS = 5 * 60 * 20;
    /// The night is slept through when the time is set back to morning.
    private static final long MORNING_UNTIL = 1000;
    private static final double CHEAPER_ANVIL = 0.2;
    private static final int THEODEN_HITS = 4;
    private static final long THEODEN_WINDOW_MS = 10_000;
    private static final long THEODEN_COOLDOWN_MS = 30_000;
    private static final int THEODEN_TICKS = 120;

    private final Plugin plugin;
    /// While a lengthened effect is being given, so that it isn't lengthened again.
    private boolean lengthening;
    /// When monsters last struck each wearer of the Circlet of Théoden, and when it may next help them.
    private final Map<UUID, Deque<Long>> hits = new HashMap<>();
    private final Map<UUID, Long> theodenReady = new HashMap<>();

    CircletEffects(Plugin plugin) {
        this.plugin = plugin;
    }

    void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                Effects.scale(player, Attribute.MOVEMENT_SPEED, ELWING_KEY,
                        elwing(player) ? ItemPower.amount(Adornment.DIADEM_OF_ELWING.id(), NIGHT_SPEED) : 0);
            }
        }, 20L, 20L);
    }

    // ------------------------------------------------------------------ Diadem of Elwing

    /// Wearing the diadem at night, with nothing between you and the sky.
    private static boolean elwing(Player player) {
        World world = player.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) return false;
        long time = world.getTime();
        if (time < 13000 || time > 23000) return false;
        Location at = player.getLocation();
        return world.getHighestBlockYAt(at) < at.getBlockY() && Adornments.wears(player, Adornment.DIADEM_OF_ELWING);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL || !(event.getEntity() instanceof Player player)
                || !elwing(player)) return;
        event.setDamage(event.getDamage() * ItemPower.reduction(Adornment.DIADEM_OF_ELWING.id(), NIGHT_FALL));
    }

    // ------------------------------------------------------------------ Winged Crown, Crown of Durin, Théoden

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStrike(EntityDamageByEntityEvent event) {
        Player by = Effects.archer(event);
        if (by == null) by = Effects.meleeAttacker(event);
        if (by != null && event.getEntity() instanceof Raider && Adornments.wears(by, Adornment.WINGED_CROWN)) {
            event.setDamage(event.getDamage() * ItemPower.bonus(Adornment.WINGED_CROWN.id(), RAIDER_BONUS));
        }
        if (!(event.getEntity() instanceof Player player) || monsterBehind(event.getDamager()) == null) return;
        if (player.getWorld().getHighestBlockYAt(player.getLocation()) > player.getLocation().getBlockY() + 1
                && Adornments.wears(player, Adornment.CROWN_OF_DURIN)) {
            event.setDamage(event.getDamage() * ItemPower.reduction(Adornment.CROWN_OF_DURIN.id(), LESS_UNDERGROUND));
        }
        if (Adornments.wears(player, Adornment.CIRCLET_OF_THEODEN)) theoden(player);
    }

    /// The monster that struck, directly or with something it shot.
    private static @Nullable Entity monsterBehind(Entity damager) {
        if (damager instanceof Enemy) return damager;
        if (damager instanceof Projectile shot && shot.getShooter() instanceof Enemy shooter) return (Entity) shooter;
        return null;
    }

    /// Hard pressed: struck by monsters 4 times in 10 seconds, it gives Resistance I, at most each 30 seconds.
    private void theoden(Player player) {
        long now = System.currentTimeMillis();
        Deque<Long> recent = hits.computeIfAbsent(player.getUniqueId(), id -> new ArrayDeque<>());
        recent.addLast(now);
        while (!recent.isEmpty() && recent.peekFirst() < now - THEODEN_WINDOW_MS) recent.removeFirst();
        if (recent.size() < THEODEN_HITS || now < theodenReady.getOrDefault(player.getUniqueId(), 0L)) return;
        recent.clear();
        theodenReady.put(player.getUniqueId(), now + THEODEN_COOLDOWN_MS);
        Buffs.grant(player, PotionEffectType.RESISTANCE, THEODEN_TICKS, 0, Adornment.CIRCLET_OF_THEODEN.id(), true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        hits.remove(event.getPlayer().getUniqueId());
        theodenReady.remove(event.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------ Circlet of Idril

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStalk(EntityTargetLivingEntityEvent event) {
        if (!(event.getTarget() instanceof Player player) || !(event.getEntity() instanceof LivingEntity mob)
                || !(mob instanceof Enemy) || !mob.getWorld().equals(player.getWorld())
                || mob.getLocation().distanceSquared(player.getLocation()) > IDRIL_RANGE * IDRIL_RANGE
                || !Adornments.wears(player, Adornment.CIRCLET_OF_IDRIL)) return;
        Vector toMob = mob.getEyeLocation().toVector().subtract(player.getEyeLocation().toVector());
        boolean behind = toMob.lengthSquared() > 0 && player.getEyeLocation().getDirection().dot(toMob.normalize()) < 0;
        if (behind || !player.hasLineOfSight(mob)) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, IDRIL_TICKS, 0, true, false, false));
        }
    }

    // ------------------------------------------------------------------ Circlet of Galadriel

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrink(EntityPotionEffectEvent event) {
        if (lengthening || event.getCause() != EntityPotionEffectEvent.Cause.POTION_DRINK
                || !(event.getEntity() instanceof Player player)) return;
        PotionEffect effect = event.getNewEffect();
        if (effect == null || effect.isInfinite() || effect.getDuration() < 2
                || (event.getAction() != EntityPotionEffectEvent.Action.ADDED
                && event.getAction() != EntityPotionEffectEvent.Action.CHANGED)
                || !Adornments.wears(player, Adornment.CIRCLET_OF_GALADRIEL)) return;
        event.setCancelled(true);
        lengthening = true;
        try {
            int longer = (int) Math.round(effect.getDuration()
                    * ItemPower.bonus(Adornment.CIRCLET_OF_GALADRIEL.id(), LONGER_POTIONS));
            player.addPotionEffect(effect.withDuration(longer));
        } finally {
            lengthening = false;
        }
    }

    // ------------------------------------------------------------------ Circlet of Arwen

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWake(PlayerBedLeaveEvent event) {
        Player player = event.getPlayer();
        if (player.getWorld().getTime() >= MORNING_UNTIL || !Adornments.wears(player, Adornment.CIRCLET_OF_ARWEN)) return;
        Buffs.grant(player, PotionEffectType.ABSORPTION, ARWEN_TICKS, 0, Adornment.CIRCLET_OF_ARWEN.id(), true);
    }

    // ------------------------------------------------------------------ Circlet of Fëanor

    @EventHandler(priority = EventPriority.HIGH)
    public void onAnvil(PrepareAnvilEvent event) {
        if (!(event.getView().getPlayer() instanceof Player player)
                || !Adornments.wears(player, Adornment.CIRCLET_OF_FEANOR)) return;
        int cost = event.getView().getRepairCost();
        if (cost <= 1) return;
        int cheaper = (int) Math.round(cost * ItemPower.reduction(Adornment.CIRCLET_OF_FEANOR.id(), CHEAPER_ANVIL));
        event.getView().setRepairCost(Math.max(1, cheaper));
    }
}
