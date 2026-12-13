package dev.grapeofwrath.ardanborn.items.rings;

import dev.grapeofwrath.ardanborn.items.Buffs;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.Growth;
import dev.grapeofwrath.ardanborn.items.Notices;
import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.Ores;
import dev.grapeofwrath.ardanborn.adornments.AdornmentEffects;
import dev.grapeofwrath.ardanborn.items.lore.Miruvor;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;
import org.bukkit.entity.PigZombie;
import org.bukkit.entity.PiglinAbstract;
import org.bukkit.entity.Player;
import org.bukkit.entity.WitherSkeleton;
import org.bukkit.entity.memory.MemoryKey;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/// Wearing a Ring of Power: putting it on and off, its powers, and the Shadow it builds.
///
/// A ring is worn in the off-hand; right-click puts it on or takes it off. While it's on, Shadow (0–100,
/// kept on the player) rises at the ring's rate; while no ring is on, it falls 1 every 10 seconds.
/// - 25+: whispers.
/// - 50+: Darkness pulses and Hunger.
/// - 75+: Wither while worn, and when hurt the ring may put itself on.
/// - 100: the ring betrays you. It drops away, you wither, Shadow falls to 50, and the Enemy's servants
///   come for you (Ringwraiths, for the One Ring).
public final class RingBearer implements Listener {
    private static final NamespacedKey SHADOW = Keys.key("shadow");
    private static final NamespacedKey WORN = Keys.key("ring_worn");
    /// On mobs sent by a betraying ring, so they drop nothing and leave when their hunt ends.
    public static final NamespacedKey SERVANT = Keys.key("ring_servant");

    private static final double MAX = 100;
    private static final double DECAY_PER_SECOND = 0.1;
    private static final double DEATHLESS_COST = 40;
    /// The One Ring is surer of its bearer: Deathless costs it less.
    private static final double ONE_DEATHLESS_COST = 10;
    private static final double GREED_PER_ORE = 0.8;
    private static final long HUNT_TICKS = 2400; // 2 minutes
    private static final double EYE_SHADOW_PER_SECOND = 0.4;
    private static final double MORDOR_RANGE = 24;
    private static final int NAZGUL_EVERY_SECONDS = 180;
    private static final double NAZGUL_CHANCE = 0.3;
    private static final Set<EntityDamageEvent.DamageCause> UNSTOPPABLE = EnumSet.of(
            EntityDamageEvent.DamageCause.VOID, EntityDamageEvent.DamageCause.KILL,
            EntityDamageEvent.DamageCause.SUICIDE);
    private static final List<String> WHISPERS = List.of(
            "…on the finger, precious, where it belongs…", "…given to us it was, precious, not to them…",
            "…He sees us precious! Gollum! Gollum!…", "…Nasty to takes it off, nasty, nasssssty…",
            "…THIEVES! They'll steal it from us precious…");
    /// Where the curse deepens: whispers, then Hunger and Darkness, then Wither.
    private static final double RISING = 25;
    private static final double HEAVY = 50;
    private static final double CONSUMING = 75;

    private Plugin plugin;
    /// How fast Shadow builds, from `rings.shadow-rate`.
    private static double rate = 1.0;
    /// Each player's Shadow bar, shown while they have any Shadow.
    private final Map<UUID, BossBar> bars = new HashMap<>();

    // The grip of the One Ring in the Nether.
    private static final double GRIP_FLOOR = 0.10;
    private static final double GRIP_FRIEND_RANGE = 8;
    private static final double GRIP_PER_FRIEND = 0.05;
    private static final double GRIP_FRIEND_CAP = 0.15;
    private static final long GRIP_WAIT_MS = 1000;
    /// After the ring comes off, clicks are ignored this long, so a hurried hand doesn't put it straight back on.
    private static final long SETTLE_MS = 1000;
    private static final int OFF_HAND_SLOT = 40;
    /// When each player last failed to let the One Ring go.
    private final Map<UUID, Long> lastFailed = new HashMap<>();
    /// Until when each player's clicks are ignored, having just taken the One Ring off.
    private final Map<UUID, Long> settling = new HashMap<>();
    /// The tick in which each player's last main-hand right-click was taken by something else.
    private final Map<UUID, Integer> mainHandUsed = new HashMap<>();
    /// How many ticks apart one click's main-hand and off-hand halves may arrive.
    private static final int SAME_CLICK_TICKS = 2;
    /// Seconds since each Vilya bearer's last healing pulse.
    private final Map<UUID, Integer> vilyaPulse = new HashMap<>();
    /// Seconds since each Nenya bearer last hastened the saplings about them.
    private final Map<UUID, Integer> nenyaPulse = new HashMap<>();
    /// Seconds since each bearer of the One Ring last turned a monster upon another.
    private final Map<UUID, Integer> dominionPulse = new HashMap<>();
    /// Monsters turned by the One Ring, and the tick until which they leave players be.
    private static final Map<UUID, Integer> dominated = new HashMap<>();
    private static final int SIGHT_TICKS = 260;
    /// On a blaze or magma cube struck by Narya's bearer, which may then fight back.
    private static final String PROVOKED = "ardanborn_narya_provoked";
    private static final double NENYA_RANGE = 16;
    private static final double NENYA_CROP_CHANCE = 0.5;
    private static final int DOMINION_EVERY_SECONDS = 10;
    private static final double DOMINION_RANGE = 12;
    private static final double DOMINION_VICTIM_RANGE = 16;
    private static final int DOMINION_TICKS = 200;
    /// Seconds each player has spent under the Eye (carrying the One Ring in the Nether), this visit.
    private final Map<UUID, Integer> eyeSeconds = new HashMap<>();

    void start(Plugin plugin) {
        this.plugin = plugin;
        loadConfig(plugin);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickAll, 20L, 20L);
        Miruvor.onDrink(player -> addShadow(player, -15));
        RingwraithHunts.start(plugin);
    }

    /// Reads `rings.shadow-rate`, on start and on reload.
    public static void loadConfig(Plugin plugin) {
        rate = Math.clamp(plugin.getConfig().getDouble("rings.shadow-rate", 1.0), 0.1, 2.0);
    }

    // ------------------------------------------------------------------ Shadow

    public static double shadow(Player player) {
        return player.getPersistentDataContainer().getOrDefault(SHADOW, PersistentDataType.DOUBLE, 0.0);
    }

    public static void setShadow(Player player, double value) {
        double clamped = Math.max(0, Math.min(MAX, value));
        player.getPersistentDataContainer().set(SHADOW, PersistentDataType.DOUBLE, clamped);
    }

    public static void addShadow(Player player, double amount) {
        setShadow(player, shadow(player) + amount);
    }

    // ------------------------------------------------------------------ wearing

    /** The ring a player is wearing right now, or null: on, and held in the off-hand. */
    public static @Nullable RingType worn(Player player) {
        if (!player.getPersistentDataContainer().getOrDefault(WORN, PersistentDataType.BOOLEAN, false)) return null;
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (Rings.isStale(offHand)) return null;
        return Rings.typeOf(offHand);
    }

    private static void setWorn(Player player, boolean worn) {
        player.getPersistentDataContainer().set(WORN, PersistentDataType.BOOLEAN, worn);
        if (!worn) unsight(player);
    }

    /// A right-click sends the main hand's use and then the off-hand's. When something takes the main hand's
    /// (Ore-sense, say, with a pickaxe), the same click must not put the ring on or off as well.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onMainHandUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.useItemInHand() != Event.Result.DENY || Rings.typeOf(event.getItem()) != null) return;
        mainHandUsed.put(event.getPlayer().getUniqueId(), Bukkit.getCurrentTick());
    }

    @EventHandler
    public void onToggle(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        RingType type = Rings.typeOf(event.getItem());
        if (type == null) return;
        Player player = event.getPlayer();
        // The two hands' clicks may reach the server a tick apart; a new click can't come sooner than 4 ticks.
        if (event.getHand() == EquipmentSlot.OFF_HAND
                && Bukkit.getCurrentTick() - mainHandUsed.getOrDefault(player.getUniqueId(), -100) <= SAME_CLICK_TICKS) {
            event.setCancelled(true);
            return;
        }
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.OFF_HAND) {
            Notices.actionBar(player, Component.text("The ring is worn from the off-hand.", NamedTextColor.GRAY));
            return;
        }
        if (Rings.isStale(event.getItem())) {
            player.getInventory().setItemInOffHand(null);
            Rings.crumbleMessage(player);
            return;
        }
        Long settled = settling.get(player.getUniqueId());
        if (settled != null && System.currentTimeMillis() < settled) return; // just taken off: a click too many
        boolean on = worn(player) == null;
        if (!on && type == RingType.ONE && inTheNether(player)) {
            if (!letGo(player, "Your hand will not let it go…")) return;
            settling.put(player.getUniqueId(), System.currentTimeMillis() + SETTLE_MS);
        }
        setWorn(player, on);
        player.playSound(player.getLocation(), on ? Sound.BLOCK_SCULK_SHRIEKER_SHRIEK : Sound.BLOCK_CHAIN_PLACE,
                0.4f, on ? 1.6f : 1.2f);
        Notices.actionBar(player, Component.text(on ? "The ring is on your hand." : "You remove the ring.", type.color()));
    }

    // ------------------------------------------------------------------ every second

    private void tickAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            tick(player);
            showBar(player);
        }
    }

    private void tick(Player player) {
        boolean eye = underTheEye(player);
        theEye(player, eye);
        RingType ring = worn(player);
        double before = shadow(player);
        if (ring == null) {
            // Taken off, or moved out of the off-hand: it's off.
            if (player.getPersistentDataContainer().has(WORN)) setWorn(player, false);
            if (eye) {
                // The Eye sees the Ring in the Nether whether it's worn or not.
                addShadow(player, EYE_SHADOW_PER_SECOND * rate);
                applyCurse(player, shadow(player));
                return;
            }
            if (before > 0) setShadow(player, before - DECAY_PER_SECOND);
            return;
        }
        addShadow(player, (ring.shadowPerSecond() * AdornmentEffects.ringShadow(player)
                + (eye ? EYE_SHADOW_PER_SECOND : 0)) * rate);
        double shadow = shadow(player);
        applyPowers(player, ring);
        applyCurse(player, shadow);
        if (shadow >= MAX) betray(player, ring);
    }

    // ------------------------------------------------------------------ the Eye (the One Ring in the Nether)

    /** Carrying the One Ring (worn or not) in the Nether, where the Eye can see it. */
    public static boolean underTheEye(Player player) {
        return player.getWorld().getEnvironment() == World.Environment.NETHER
                && RingwraithHunts.carries(player, RingType.ONE);
    }

    /// While the Eye is on you: the burden slows you, the Nether's creatures come for you every few
    /// seconds, and now and then Ringwraiths are sent to hunt you down.
    private void theEye(Player player, boolean eye) {
        UUID id = player.getUniqueId();
        if (!eye) {
            eyeSeconds.remove(id);
            return;
        }
        Integer seconds = eyeSeconds.get(id);
        if (seconds == null) {
            Notices.actionBar(player, Component.text("The Eye is turned on you.", NamedTextColor.DARK_RED)
                    .decoration(TextDecoration.ITALIC, true));
            player.playSound(player.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 1f, 0.5f);
            seconds = 0;
        }
        seconds++;
        eyeSeconds.put(id, seconds);

        // The burden.
        effect(player, PotionEffectType.SLOWNESS, 1);

        if (seconds % 5 == 0) stirMordor(player);
        if (seconds % NAZGUL_EVERY_SECONDS == 0 && ThreadLocalRandom.current().nextDouble() < NAZGUL_CHANCE) {
            Notices.actionBar(player, Component.text("The Nazgûl have gone forth…", NamedTextColor.DARK_GRAY)
                    .decoration(TextDecoration.ITALIC, true));
            RingwraithHunts.hunt(player, 2, 24, 32, RingBearer::underTheEye, RingBearer::underTheEye);
        }
    }

    /// The Nether's hostile creatures within reach turn on the bearer, piglins too, gold or no gold.
    /// Zombified piglins are left alone; they'd bring the whole horde.
    private static void stirMordor(Player player) {
        for (Entity near : player.getNearbyEntities(MORDOR_RANGE, MORDOR_RANGE / 2, MORDOR_RANGE)) {
            if (!(near instanceof Mob mob) || !(mob instanceof Enemy) || mob instanceof PigZombie) continue;
            if (isServant(mob) || player.equals(mob.getTarget())) continue;
            if (mob instanceof PiglinAbstract) mob.setMemory(MemoryKey.ANGRY_AT, player.getUniqueId());
            mob.setTarget(player);
        }
    }

    // ------------------------------------------------------------------ the grip (the One Ring in the Nether)

    private static boolean inTheNether(Player player) {
        return player.getWorld().getEnvironment() == World.Environment.NETHER;
    }

    /// The chance that the One Ring lets go, under the Eye: less as Shadow grows, more with friends beside you.
    static double letGoChance(Player player) {
        double alone = Math.max(GRIP_FLOOR, (MAX - shadow(player)) / MAX);
        int friends = Effects.company(player, GRIP_FRIEND_RANGE).size() - 1;
        return Math.min(1.0, alone + Math.min(GRIP_FRIEND_CAP, friends * GRIP_PER_FRIEND));
    }

    /// One try at letting the One Ring go. After a failure, tries in the next second fail too.
    private boolean letGo(Player player, String failure) {
        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long failed = lastFailed.get(id);
        boolean waiting = failed != null && now - failed < GRIP_WAIT_MS;
        if (waiting || ThreadLocalRandom.current().nextDouble() >= letGoChance(player)) {
            if (!waiting) lastFailed.put(id, now);
            Notices.actionBar(player, Component.text(failure, RingType.ONE.color()));
            return false;
        }
        lastFailed.remove(id);
        return true;
    }

    private static boolean isOne(@Nullable ItemStack stack) {
        return Rings.typeOf(stack) == RingType.ONE;
    }

    private static void cannotLetGo(Player player) {
        Notices.actionBar(player, Component.text("You cannot let it from your grasp!", RingType.ONE.color()));
    }

    /// Dropping it, with Q or out of the inventory screen. Worn, it cannot be; once off, it takes a roll.
    @EventHandler(ignoreCancelled = true)
    public void onDropOne(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (!inTheNether(player) || !isOne(event.getItemDrop().getItemStack())) return;
        if (worn(player) == RingType.ONE) {
            event.setCancelled(true);
            cannotLetGo(player);
            return;
        }
        if (!letGo(player, "You tighten your grip…")) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwapOne(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!inTheNether(player) || worn(player) != RingType.ONE) return;
        event.setCancelled(true);
        cannotLetGo(player);
    }

    /// Moving it in the inventory screen. Worn, the off-hand slot is shut; once off, it moves freely among your own
    /// things, but laying it in a container takes a roll.
    @EventHandler(ignoreCancelled = true)
    public void onClickOne(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !inTheNether(player)) return;
        boolean offHandSlot = event.getClickedInventory() instanceof PlayerInventory && event.getSlot() == OFF_HAND_SLOT;
        if (worn(player) == RingType.ONE) {
            if (offHandSlot || event.getClick() == ClickType.SWAP_OFFHAND) {
                event.setCancelled(true);
                cannotLetGo(player);
            }
            return;
        }
        Inventory top = event.getView().getTopInventory();
        if (!isContainer(top)) return;
        boolean intoTop = top.equals(event.getClickedInventory());
        ItemStack hotbar = event.getHotbarButton() >= 0 ? player.getInventory().getItem(event.getHotbarButton()) : null;
        boolean leaving = switch (event.getAction()) {
            case MOVE_TO_OTHER_INVENTORY -> !intoTop && isOne(event.getCurrentItem());
            case PLACE_ALL, PLACE_ONE, PLACE_SOME, SWAP_WITH_CURSOR -> intoTop && isOne(event.getCursor());
            case HOTBAR_SWAP -> intoTop && isOne(hotbar);
            default -> false;
        };
        if (leaving && !letGo(player, "You tighten your grip…")) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDragOne(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !inTheNether(player)) return;
        if (!isOne(event.getOldCursor())) return;
        Inventory top = event.getView().getTopInventory();
        if (!isContainer(top)) return;
        boolean intoTop = event.getRawSlots().stream().anyMatch(slot -> slot < top.getSize());
        if (intoTop && !letGo(player, "You tighten your grip…")) event.setCancelled(true);
    }

    /// A container the player has open, rather than their own inventory screen.
    private static boolean isContainer(Inventory top) {
        return top.getType() != InventoryType.CRAFTING && top.getType() != InventoryType.CREATIVE;
    }

    /// The Shadow bar: shown while there is any Shadow, filled to it, and named and colored for its stage.
    private void showBar(Player player) {
        double shadow = shadow(player);
        UUID id = player.getUniqueId();
        if (shadow <= 0) {
            BossBar bar = bars.remove(id);
            if (bar != null) player.hideBossBar(bar);
            return;
        }
        String stage;
        BossBar.Color color;
        if (shadow >= CONSUMING) {
            stage = "Consuming";
            color = BossBar.Color.PURPLE;
        } else if (shadow >= HEAVY) {
            stage = "Heavy";
            color = BossBar.Color.RED;
        } else if (shadow >= RISING) {
            stage = "Rising";
            color = BossBar.Color.YELLOW;
        } else {
            stage = "Faint";
            color = BossBar.Color.WHITE;
        }
        Component title = Component.text("Shadow " + (int) shadow + " · " + stage);
        float progress = (float) Math.min(1, shadow / MAX);
        BossBar bar = bars.get(id);
        if (bar == null) {
            bar = BossBar.bossBar(title, progress, color, BossBar.Overlay.NOTCHED_20);
            bars.put(id, bar);
            player.showBossBar(bar);
        } else {
            bar.name(title).progress(progress).color(color);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastFailed.remove(event.getPlayer().getUniqueId());
        settling.remove(event.getPlayer().getUniqueId());
        mainHandUsed.remove(event.getPlayer().getUniqueId());
        nenyaPulse.remove(event.getPlayer().getUniqueId());
        dominionPulse.remove(event.getPlayer().getUniqueId());
        Buffs.forget(event.getPlayer().getUniqueId());
        BossBar bar = bars.remove(event.getPlayer().getUniqueId());
        if (bar != null) event.getPlayer().hideBossBar(bar);
    }

    private static void effect(LivingEntity target, PotionEffectType type, int amplifier) {
        effect(target, type, amplifier, "ring");
    }

    /// Through [Buffs], so that a ring's buff and another source's stack.
    private static void effect(LivingEntity target, PotionEffectType type, int amplifier, String source) {
        Buffs.grant(target, type, 60, amplifier, source, false);
    }

    /// Night Vision under 10 seconds flickers, so the ring gives it longer and takes it back when it comes off.
    private static void sight(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, SIGHT_TICKS, 0, true, false, true));
    }

    /// Takes back what only the One Ring gives, when a ring comes off: the effects it gave are ambient and
    /// without particles, unlike a potion's or a beacon's.
    private static void unsight(Player player) {
        for (PotionEffectType type : List.of(PotionEffectType.NIGHT_VISION, PotionEffectType.INVISIBILITY)) {
            PotionEffect effect = player.getPotionEffect(type);
            if (effect != null && effect.isAmbient() && !effect.hasParticles()) player.removePotionEffect(type);
        }
    }

    private void applyPowers(Player player, RingType ring) {
        switch (ring) {
            case NARYA -> {
                effect(player, PotionEffectType.FIRE_RESISTANCE, 0);
                for (Entity near : player.getNearbyEntities(8, 4, 8)) {
                    if (near instanceof Player ally) effect(ally, PotionEffectType.STRENGTH, 0, "narya");
                }
                effect(player, PotionEffectType.STRENGTH, 0);
                player.setFreezeTicks(0);
            }
            case NENYA -> {
                effect(player, PotionEffectType.WATER_BREATHING, 0);
                effect(player, PotionEffectType.DOLPHINS_GRACE, 0);
                effect(player, PotionEffectType.RESISTANCE, 0);
                int seconds = nenyaPulse.merge(player.getUniqueId(), 1, Integer::sum);
                if (seconds >= Growth.PULSE_SECONDS) {
                    nenyaPulse.put(player.getUniqueId(), 0);
                    Growth.hastenSaplings(player.getLocation(), NENYA_RANGE);
                }
            }
            case VILYA -> {
                effect(player, PotionEffectType.SPEED, 0);
                effect(player, PotionEffectType.JUMP_BOOST, 0);
                int seconds = vilyaPulse.merge(player.getUniqueId(), 1, Integer::sum);
                if (seconds >= 5) {
                    vilyaPulse.put(player.getUniqueId(), 0);
                    mend(player);
                    for (Entity near : player.getNearbyEntities(8, 4, 8)) {
                        if (near instanceof Player ally) mend(ally);
                    }
                }
            }
            case ONE -> {
                effect(player, PotionEffectType.STRENGTH, 1);
                effect(player, PotionEffectType.RESISTANCE, 0);
                effect(player, PotionEffectType.REGENERATION, 0);
                player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 60, 0, true, false, true));
                sight(player);
                int seconds = dominionPulse.merge(player.getUniqueId(), 1, Integer::sum);
                if (seconds >= DOMINION_EVERY_SECONDS) {
                    dominionPulse.put(player.getUniqueId(), 0);
                    dominion(player);
                }
            }
            default -> {
                // The Seven and the Nine act through events.
            }
        }
    }

    /// The One Ring: a monster near the bearer turns on the monster nearest to it, and leaves players be awhile.
    private static void dominion(Player player) {
        List<Mob> near = new java.util.ArrayList<>();
        for (Entity entity : player.getNearbyEntities(DOMINION_RANGE, DOMINION_RANGE / 2, DOMINION_RANGE)) {
            if (entity instanceof Monster monster && !(entity instanceof org.bukkit.entity.Boss)
                    && !isServant(entity) && !monster.isDead()) near.add(monster);
        }
        if (near.size() < 2) return;
        Mob turned = near.get(ThreadLocalRandom.current().nextInt(near.size()));
        LivingEntity victim = null;
        double best = DOMINION_VICTIM_RANGE * DOMINION_VICTIM_RANGE;
        for (Mob other : near) {
            double distance = other.getLocation().distanceSquared(turned.getLocation());
            if (other != turned && distance < best) {
                best = distance;
                victim = other;
            }
        }
        if (victim == null) return;
        dominated.put(turned.getUniqueId(), Bukkit.getCurrentTick() + DOMINION_TICKS);
        turned.setTarget(victim);
        turned.getWorld().spawnParticle(Particle.SMOKE, turned.getEyeLocation(), 8, 0.2, 0.2, 0.2, 0.01);
    }

    private static void mend(Player target) {
        var attr = target.getAttribute(Attribute.MAX_HEALTH);
        double max = attr == null ? 20.0 : attr.getValue();
        if (target.isDead() || target.getHealth() >= max) return;
        target.heal(2.0, org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason.MAGIC);
        target.getWorld().spawnParticle(Particle.HEART, target.getLocation().add(0, 1.8, 0), 2, 0.3, 0.2, 0.3, 0);
    }

    private static void applyCurse(Player player, double shadow) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (shadow >= RISING && random.nextDouble() < 0.08) {
            String whisper = WHISPERS.get(random.nextInt(WHISPERS.size()));
            player.sendMessage(Component.text(whisper, NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, true));
            player.playSound(player.getLocation(), Sound.AMBIENT_CAVE, 0.5f, 0.6f);
        }
        if (shadow >= HEAVY) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 60, 0, true, false, true));
            if (random.nextDouble() < 0.07) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 80, 0, true, false, true));
            }
        }
        if (shadow >= CONSUMING) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 60, 0, true, false, true));
        }
    }

    // ------------------------------------------------------------------ betrayal

    /// At full Shadow the ring betrays its bearer. Elsewhere it forsakes them and is cast away; but under the Eye
    /// the One Ring will not leave the hand, and puts itself on.
    private void betray(Player player, RingType ring) {
        boolean clings = ring == RingType.ONE && inTheNether(player);
        String words = clings ? "The ring returns to your hand, and the Eye is on you!"
                : "The ring has forsaken you, and is gone from your hand!";
        String cry = clings ? "I SEE YOU..." : "MY PRECIOUS!!";
        ItemStack stack = player.getInventory().getItemInOffHand().clone();
        if (!clings) player.getInventory().setItemInOffHand(null);
        setWorn(player, clings);
        setShadow(player, 50);
        player.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 200, 1, false, true, true));
        player.sendMessage(Component.text(words, NamedTextColor.DARK_RED));
        player.showTitle(Title.title(
                Component.text("Betrayed", NamedTextColor.DARK_RED),
                Component.text(cry, NamedTextColor.RED),
                Title.Times.times(Duration.ofMillis(250), Duration.ofSeconds(4), Duration.ofSeconds(1))));
        player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.6f, 1.4f);

        if (!clings) {
            Location drop = landingSpot(player);
            Item item = player.getWorld().dropItem(drop, stack);
            item.setThrower(player.getUniqueId());
        }

        if (ring == RingType.ONE) {
            for (int i = 0; i < 3; i++) spawnRingwraith(player);
        } else {
            for (int i = 0; i < 2; i++) spawnServant(player);
        }
    }

    /// A random safe spot up to 16 blocks away (air with something solid below), or the player's feet.
    private static Location landingSpot(Player player) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location origin = player.getLocation();
        for (int attempt = 0; attempt < 12; attempt++) {
            int dx = random.nextInt(-16, 17);
            int dz = random.nextInt(-16, 17);
            for (int dy = 3; dy >= -3; dy--) {
                Block block = origin.clone().add(dx, dy, dz).getBlock();
                if (block.getType().isAir() && block.getRelative(0, -1, 0).getType().isSolid()) {
                    return block.getLocation().add(0.5, 0.2, 0.5);
                }
            }
        }
        return origin;
    }

    private void spawnServant(Player player) {
        Location at = spawnNear(player);
        WitherSkeleton servant = player.getWorld().spawn(at, WitherSkeleton.class, mob -> {
            mob.customName(Component.text("Servant of the Enemy", NamedTextColor.DARK_GRAY));
            RingwraithHunts.markServant(mob);
        });
        servant.setTarget(player);
        dismissLater(servant);
    }

    private void spawnRingwraith(Player player) {
        for (Entity entity : RingwraithHunts.spawnRingwraith(spawnNear(player))) {
            if (entity instanceof WitherSkeleton wraith) wraith.setTarget(player);
            dismissLater(entity);
        }
    }

    static Location spawnNear(Player player) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location origin = player.getLocation();
        for (int attempt = 0; attempt < 10; attempt++) {
            Location at = origin.clone().add(random.nextInt(-6, 7), 0, random.nextInt(-6, 7));
            Block feet = at.getBlock();
            if (feet.isPassable() && feet.getRelative(0, 1, 0).isPassable()
                    && feet.getRelative(0, 2, 0).isPassable() && feet.getRelative(0, -1, 0).getType().isSolid()) {
                return feet.getLocation().add(0.5, 0, 0.5);
            }
        }
        return origin;
    }

    private void dismissLater(Entity entity) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (entity.isValid()) entity.remove();
        }, HUNT_TICKS);
    }

    @EventHandler
    public void onServantDeath(EntityDeathEvent event) {
        if (!event.getEntity().getPersistentDataContainer().has(SERVANT)) return;
        event.getDrops().clear();
    }

    /** Whether a mob was sent by a betraying ring (a Servant of the Enemy or a Ringwraith). */
    public static boolean isServant(@Nullable Entity entity) {
        return entity != null && entity.getPersistentDataContainer().has(SERVANT);
    }

    // ------------------------------------------------------------------ powers that act through events

    /// The ring wants to be worn: at 75+ Shadow, being hurt may slip it on.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (shadow(player) < CONSUMING || worn(player) != null) return;
        if (Rings.typeOf(player.getInventory().getItemInOffHand()) == null) return;
        if (ThreadLocalRandom.current().nextDouble() >= 0.2) return;
        setWorn(player, true);
        Notices.actionBar(player, Component.text("Unbidden, the ring is on your hand…", NamedTextColor.DARK_RED));
    }

    /// Deathless (the Nine and the One): a killing blow leaves you at 1 heart, for a price.
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLethal(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (UNSTOPPABLE.contains(event.getCause())) return;
        RingType ring = worn(player);
        if (ring == null || !ring.deathless()) return;
        if (player.getHealth() - event.getFinalDamage() > 0) return;
        event.setCancelled(true);
        player.setHealth(2.0); // 1 heart
        addShadow(player, ring == RingType.ONE ? ONE_DEATHLESS_COST : DEATHLESS_COST);
        player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1, 0), 30, 0.4, 0.6, 0.4, 0.02);
        Notices.actionBar(player, Component.text("Death came, and the ring denied it.", NamedTextColor.DARK_RED));
    }

    /// The wraith-world (the Nine and the One): monsters far off don't notice you.
    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetLivingEntityEvent event) {
        if (!(event.getTarget() instanceof Player player)) return;
        Integer until = dominated.get(event.getEntity().getUniqueId());
        if (until != null) {
            if (until > Bukkit.getCurrentTick()) {
                event.setCancelled(true); // under the One Ring's dominion
                return;
            }
            dominated.remove(event.getEntity().getUniqueId());
        }
        EntityTargetEvent.TargetReason reason = event.getReason();
        if (reason == EntityTargetEvent.TargetReason.TARGET_ATTACKED_ENTITY
                || reason == EntityTargetEvent.TargetReason.CUSTOM) return;
        // Narya: the creatures of fire let its bearer be, unless struck.
        if ((event.getEntity() instanceof org.bukkit.entity.Blaze || event.getEntity() instanceof org.bukkit.entity.MagmaCube)
                && worn(player) == RingType.NARYA && !event.getEntity().getScoreboardTags().contains(PROVOKED)) {
            event.setCancelled(true);
            return;
        }
        if (!(event.getEntity() instanceof Monster monster) || isServant(monster)) return;
        RingType ring = worn(player);
        if (ring == null || ring.wraithRange() <= 0) return;
        if (!monster.getWorld().equals(player.getWorld())) return;
        if (underTheEye(player)) return; // no hiding from the Eye
        double range = ring.wraithRange();
        if (monster.getLocation().distanceSquared(player.getLocation()) > range * range) event.setCancelled(true);
    }

    /// Narya: your blows set foes alight.
    @EventHandler(ignoreCancelled = true)
    public void onStrike(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        if (worn(player) != RingType.NARYA) return;
        event.getEntity().setFireTicks(Math.max(event.getEntity().getFireTicks(), 80));
    }

    /// Narya: blazes and magma cubes harm its bearer only once struck. Magma cubes hurt by touch, without ever
    /// taking a target, so their blows are stopped here as well as their targeting.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFireCreature(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager() instanceof org.bukkit.entity.Projectile shot
                && shot.getShooter() instanceof Entity shooter ? shooter : event.getDamager();
        boolean fiery = damager instanceof org.bukkit.entity.Blaze || damager instanceof org.bukkit.entity.MagmaCube;
        if (!fiery) {
            // Struck by the bearer: that creature may now fight back.
            Entity target = event.getEntity();
            if ((target instanceof org.bukkit.entity.Blaze || target instanceof org.bukkit.entity.MagmaCube)
                    && damager instanceof Player player && worn(player) == RingType.NARYA) {
                target.addScoreboardTag(PROVOKED);
            }
            return;
        }
        if (event.getEntity() instanceof Player player && worn(player) == RingType.NARYA
                && !damager.getScoreboardTags().contains(PROVOKED)) event.setCancelled(true);
    }

    /// Narya: the cold of powder snow has no hold on you.
    @EventHandler(ignoreCancelled = true)
    public void onFreeze(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FREEZE && event.getEntity() instanceof Player player
                && worn(player) == RingType.NARYA) event.setCancelled(true);
    }

    /// Nenya: crops near its bearer grow faster.
    @EventHandler(ignoreCancelled = true)
    public void onGrow(org.bukkit.event.block.BlockGrowEvent event) {
        Location at = event.getBlock().getLocation().add(0.5, 0.5, 0.5);
        for (Player player : at.getNearbyPlayers(NENYA_RANGE)) {
            if (worn(player) == RingType.NENYA) {
                if (ThreadLocalRandom.current().nextDouble() < NENYA_CROP_CHANCE) Growth.growAgain(event.getBlock());
                return;
            }
        }
    }

    /// Vilya: firework boosts in flight last twice as long.
    @EventHandler(ignoreCancelled = true)
    public void onBoost(com.destroystokyo.paper.event.player.PlayerElytraBoostEvent event) {
        if (worn(event.getPlayer()) != RingType.VILYA) return;
        var firework = event.getFirework();
        firework.setTicksToDetonate(firework.getTicksToDetonate() * 2);
    }

    /// Nenya: what you carry is preserved.
    @EventHandler(ignoreCancelled = true)
    public void onWear(PlayerItemDamageEvent event) {
        if (worn(event.getPlayer()) == RingType.NENYA) event.setCancelled(true);
    }

    /// The Seven: ores yield more, and sometimes gold, but each one feeds your greed.
    @EventHandler(ignoreCancelled = true)
    public void onOre(BlockDropItemEvent event) {
        Player player = event.getPlayer();
        if (worn(player) != RingType.SEVEN) return;
        Material ore = event.getBlockState().getType();
        if (!Ores.isOre(ore)) return;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        // Like two more levels of Fortune: ×1 half the time, else ×2 or ×3.
        int roll = random.nextInt(4);
        int multiplier = roll < 2 ? 1 : roll;
        for (Item drop : event.getItems()) {
            ItemStack stack = drop.getItemStack();
            if (stack.getType() == ore) continue; // Silk Touch: the ore block itself
            stack.setAmount(Math.min(stack.getMaxStackSize(), stack.getAmount() * multiplier));
            drop.setItemStack(stack);
        }
        if (random.nextDouble() < 0.15) {
            event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation().add(0.5, 0.5, 0.5),
                    ItemStack.of(Material.GOLD_NUGGET, random.nextInt(1, 4)));
        }
        addShadow(player, GREED_PER_ORE * rate);
    }
}
