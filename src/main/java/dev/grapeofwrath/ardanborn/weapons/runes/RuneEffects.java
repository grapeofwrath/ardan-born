package dev.grapeofwrath.ardanborn.weapons.runes;

import com.destroystokyo.paper.event.server.ServerTickStartEvent;
import dev.grapeofwrath.ardanborn.items.Notices;
import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.Ores;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.heritage.powers.fisherman.DeagolsLuck;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.weapons.ArkenstonePickaxe;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.TileState;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Enemy;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;

/// What each [Rune] does. Runes work for whoever holds the item; only inscribing them is limited to Smiths.
public final class RuneEffects implements Listener {
    private static final double WESTERNESSE_BONUS = 1.3;
    private static final int FROST_TICKS = 40;
    private static final double WARNING_RANGE = 16;
    /// On arrows shot from a runed bow or crossbow: the bow's runes, so they apply when the arrow lands.
    private static final NamespacedKey PROJECTILE_RUNES = Keys.key("projectile_runes");
    private static final Particle.DustOptions WARNING_GLOW = new Particle.DustOptions(Color.fromRGB(0x6FB8FF), 0.8f);

    /// Delving: what each ore's raw drop smelts into.
    private static final Map<Material, Material> SMELTED = Map.of(
            Material.RAW_IRON, Material.IRON_INGOT,
            Material.RAW_COPPER, Material.COPPER_INGOT,
            Material.RAW_GOLD, Material.GOLD_INGOT);
    private static final List<Material> DELVING_ORES = List.of(
            Material.IRON_ORE, Material.DEEPSLATE_IRON_ORE,
            Material.COPPER_ORE, Material.DEEPSLATE_COPPER_ORE,
            Material.GOLD_ORE, Material.DEEPSLATE_GOLD_ORE);

    /// Harvest: each crop and the item it's replanted from.
    private static final Map<Material, Material> SEEDS = Map.of(
            Material.WHEAT, Material.WHEAT_SEEDS,
            Material.CARROTS, Material.CARROT,
            Material.POTATOES, Material.POTATO,
            Material.BEETROOTS, Material.BEETROOT_SEEDS,
            Material.NETHER_WART, Material.NETHER_WART);
    private static final int VEIN_LIMIT = 16;
    private static final double CLEAVING_BONUS = 1.2;
    /// Ulmo: catches that may turn to treasure, and the vanilla treasures.
    private static final Set<Material> FISH = EnumSet.of(Material.COD, Material.SALMON, Material.TROPICAL_FISH,
            Material.PUFFERFISH, Material.COOKED_COD, Material.COOKED_SALMON);
    /// Anor: what each catch becomes.
    private static final Map<Material, Material> COOKED = Map.of(
            Material.COD, Material.COOKED_COD,
            Material.SALMON, Material.COOKED_SALMON,
            Material.KELP, Material.DRIED_KELP);
    private static final List<Material> TREASURE = List.of(Material.BOW, Material.BOOK, Material.FISHING_ROD,
            Material.NAME_TAG, Material.NAUTILUS_SHELL, Material.SADDLE);
    /// Seeking: an arrow feels for monsters all around it this close...
    private static final double SEEKING_NEAR = 4;
    /// ...and further off within a cone along its path, as far as it will fly in this many ticks. A
    /// full-draw arrow moves 3 blocks a tick, so a fixed short reach gave it only a tick or two to turn.
    private static final double SEEKING_LOOKAHEAD_TICKS = 4;
    /// Cosine of the cone's half-angle (35°).
    private static final double SEEKING_CONE = Math.cos(Math.toRadians(35));
    private static final int SEEKING_TICKS = 60;
    /// How far an arrow turns toward its mark each tick.
    private static final double SEEKING_TURN = 0.3;
    private static final long AULE_TICKS = 600;
    /// Ascent: added to the step height (vanilla 0.6), so the wearer walks up a full block.
    private static final NamespacedKey ASCENT_KEY = Keys.key("rune_ascent");
    private static final double ASCENT_STEP = 0.5;
    /// Greenwood: upward speed while climbing, in blocks per tick (a ladder's), and how far ahead of the feet a
    /// wall is felt.
    private static final double CLIMB_SPEED = 0.2;
    private static final double CLIMB_REACH = 0.45;

    private Plugin plugin;
    /// Set while Vein breaks blocks, so those breaks don't start veins of their own.
    private static boolean veining = false;
    /// Set while Breadth digs the blocks around, so those don't widen again.
    private static boolean widening = false;
    /// The face each player last started digging, which decides Breadth's 3×3 plane.
    private final Map<UUID, BlockFace> digFace = new HashMap<>();

    void start(Plugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getScheduler().runTaskTimer(plugin, this::warn, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(plugin, this::mend, AULE_TICKS, AULE_TICKS);
        Bukkit.getScheduler().runTaskTimer(plugin, this::ascend, 10L, 10L);
    }

    // ------------------------------------------------------------------ Ascent (boots)

    private void ascend() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            boolean worn = Runes.has(player.getInventory().getBoots(), Rune.ASCENT);
            Effects.modifier(player, Attribute.STEP_HEIGHT, ASCENT_KEY, worn ? ASCENT_STEP : 0,
                    AttributeModifier.Operation.ADD_NUMBER);
        }
    }

    // ------------------------------------------------------------------ Greenwood (boots)

    /// Every tick, not on a timer like Ascent, so the climb is smooth.
    @EventHandler
    public void onTickStart(ServerTickStartEvent e) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (Runes.has(player.getInventory().getBoots(), Rune.GREENWOOD)) climb(player);
        }
    }

    /// Facing a wall, forward climbs it as a ladder and sneaking holds on.
    private static void climb(Player player) {
        if (player.isDead() || player.isFlying() || player.isGliding() || player.isInsideVehicle()
                || player.isSwimming() || !againstWall(player)) return;
        Vector velocity = player.getVelocity();
        if (player.isSneaking()) {
            if (!player.getLocation().subtract(0, 0.05, 0).getBlock().isPassable()) return; // standing
            velocity.setY(Math.max(velocity.getY(), 0));
        } else if (player.getCurrentInput().isForward()) {
            velocity.setY(Math.max(velocity.getY(), CLIMB_SPEED));
        } else {
            return;
        }
        player.setVelocity(velocity);
        player.setFallDistance(0);
    }

    /// Something the player would bump into just ahead of them, between their feet and their head. Blocks are
    /// judged by their collision shape, not by being solid: an open door, gate or trapdoor is solid but is
    /// passed through, and must not be climbed when walking through a doorway.
    private static boolean againstWall(Player player) {
        Vector ahead = player.getLocation().getDirection().setY(0);
        if (ahead.lengthSquared() < 1.0E-4) return false;
        BoundingBox body = player.getBoundingBox();
        ahead.normalize().multiply(CLIMB_REACH - body.getWidthX() / 2);
        // Raised off the ground, so the floor and carpets don't count.
        BoundingBox probe = body.clone().shift(ahead).expand(0, -0.1, 0, 0, 0, 0);
        World world = player.getWorld();
        for (int x = (int) Math.floor(probe.getMinX()); x <= (int) Math.floor(probe.getMaxX()); x++) {
            for (int y = (int) Math.floor(probe.getMinY()); y <= (int) Math.floor(probe.getMaxY()); y++) {
                for (int z = (int) Math.floor(probe.getMinZ()); z <= (int) Math.floor(probe.getMaxZ()); z++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (block.isPassable()) continue;
                    for (BoundingBox part : block.getCollisionShape().getBoundingBoxes()) {
                        if (part.shift(x, y, z).overlaps(probe)) return true;
                    }
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ Westernesse and Frost (melee)

    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof LivingEntity victim)) return;
        List<Rune> runes;
        boolean melee = e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || e.getCause() == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK;
        if (e.getDamager() instanceof Player player && melee) {
            runes = Runes.on(player.getInventory().getItemInMainHand());
        } else if (e.getDamager() instanceof Trident trident) {
            runes = Runes.on(trident.getItemStack());
        } else if (e.getDamager() instanceof Projectile projectile) {
            runes = projectileRunes(projectile);
        } else {
            return;
        }
        if (runes.isEmpty()) return;

        if (runes.contains(Rune.WESTERNESSE) && melee && Powers.UNDEAD.contains(victim.getType())) {
            e.setDamage(e.getDamage() * WESTERNESSE_BONUS);
        }
        if (runes.contains(Rune.FROST)) {
            victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, FROST_TICKS, 0, true, true, true));
            victim.getWorld().spawnParticle(Particle.SNOWFLAKE, victim.getLocation().add(0, 1, 0), 8, 0.3, 0.4, 0.3, 0.01);
        }
    }

    // ------------------------------------------------------------------ Frost (bows and crossbows)

    @EventHandler(ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent e) {
        List<Rune> runes = Runes.on(e.getBow());
        if (runes.isEmpty() || !(e.getProjectile() instanceof Projectile projectile)) return;
        List<String> ids = runes.stream().map(Rune::id).toList();
        projectile.getPersistentDataContainer().set(PROJECTILE_RUNES, PersistentDataType.LIST.strings(), ids);
    }

    private static List<Rune> projectileRunes(Projectile projectile) {
        List<String> ids = projectile.getPersistentDataContainer().get(PROJECTILE_RUNES, PersistentDataType.LIST.strings());
        if (ids == null) return List.of();
        return ids.stream().map(Rune::byId).filter(r -> r != null).toList();
    }

    // ------------------------------------------------------------------ Warning (Sting)

    private void warn() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!Runes.has(player.getInventory().getItemInMainHand(), Rune.WARNING)) continue;
            boolean near = false;
            for (Entity entity : player.getNearbyEntities(WARNING_RANGE, WARNING_RANGE / 2, WARNING_RANGE)) {
                if (entity instanceof Monster) {
                    near = true;
                    break;
                }
            }
            if (!near) continue;
            Notices.actionBar(player, Component.text("Your blade is kindled blue", Rune.WARNING.color()));
            Location hand = player.getLocation().add(player.getLocation().getDirection().multiply(0.5)).add(0, 1.0, 0);
            player.getWorld().spawnParticle(Particle.DUST, hand, 6, 0.15, 0.25, 0.15, 0, WARNING_GLOW);
        }
    }

    // ------------------------------------------------------------------ Delving

    /// Runs for every block a player breaks, including blocks broken through `Player#breakBlock`, so Fortune's
    /// extra drops are smelted too.
    @EventHandler(ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent e) {
        if (!DELVING_ORES.contains(e.getBlockState().getType())) return;
        ItemStack tool = e.getPlayer().getInventory().getItemInMainHand();
        if (!Runes.has(tool, Rune.DELVING)) return;
        for (Item drop : e.getItems()) {
            Material smelted = SMELTED.get(drop.getItemStack().getType());
            if (smelted != null) drop.setItemStack(drop.getItemStack().withType(smelted));
        }
    }

    // ------------------------------------------------------------------ Harvest

    /// Right-click a ripe crop with a Harvest hoe: every ripe crop in the 3×3 around it (same height) is
    /// reaped and replanted from its own drops. Each crop's break is checked with a BlockBreakEvent first,
    /// so protection plugins still apply.
    @EventHandler(ignoreCancelled = true)
    public void onReap(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) return;
        Block clicked = e.getClickedBlock();
        if (clicked == null || !isRipe(clicked)) return;
        Player player = e.getPlayer();
        ItemStack hoe = player.getInventory().getItemInMainHand();
        if (!Runes.has(hoe, Rune.HARVEST)) return;
        e.setCancelled(true);

        boolean reaped = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Block crop = clicked.getRelative(dx, 0, dz);
                if (!isRipe(crop)) continue;
                BlockBreakEvent check = new BlockBreakEvent(crop, player);
                check.setDropItems(false);
                if (!check.callEvent()) continue;
                List<ItemStack> drops = new ArrayList<>(crop.getDrops(hoe, player));
                takeSeed(drops, SEEDS.get(crop.getType()));
                Ageable young = (Ageable) crop.getBlockData();
                young.setAge(0);
                crop.setBlockData(young);
                Location at = crop.getLocation().add(0.5, 0.5, 0.5);
                for (ItemStack drop : drops) {
                    if (!drop.isEmpty()) crop.getWorld().dropItemNaturally(at, drop);
                }
                reaped = true;
            }
        }
        if (reaped) {
            player.damageItemStack(EquipmentSlot.HAND, 1);
            player.playSound(player.getLocation(), Sound.ITEM_CROP_PLANT, 1f, 1f);
        }
    }

    private static boolean isRipe(Block block) {
        return SEEDS.containsKey(block.getType())
                && block.getBlockData() instanceof Ageable crop && crop.getAge() == crop.getMaximumAge();
    }

    /// Removes one seed from the drops, for replanting. A crop with no seed among its drops is still
    /// replanted; the hoe's magic makes up the difference.
    private static void takeSeed(List<ItemStack> drops, Material seed) {
        for (ItemStack drop : drops) {
            if (drop.getType() == seed && drop.getAmount() > 0) {
                drop.setAmount(drop.getAmount() - 1);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ Vein

    /// Sneak-mining an ore with a Vein pickaxe breaks the connected ore of the same kind, up to 16 more
    /// blocks. Each block is broken as if by the player (`Player#breakBlock`), so protection plugins,
    /// Fortune, Delving, the tool's durability and every other drop effect apply as normal.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMine(BlockBreakEvent e) {
        if (veining) return;
        Player player = e.getPlayer();
        if (!player.isSneaking()) return;
        Block origin = e.getBlock();
        Material ore = origin.getType();
        if (!Ores.isOre(ore)) return;
        if (!Runes.has(player.getInventory().getItemInMainHand(), Rune.VEIN)) return;

        List<Block> vein = connected(origin, ore);
        if (vein.isEmpty()) return;
        // Next tick, once the first block is gone.
        Bukkit.getScheduler().runTask(plugin, () -> {
            veining = true;
            try {
                for (Block block : vein) {
                    if (!player.isOnline() || block.getType() != ore) continue;
                    if (!Runes.has(player.getInventory().getItemInMainHand(), Rune.VEIN)) break; // tool broke
                    player.breakBlock(block);
                }
            } finally {
                veining = false;
            }
        });
    }

    /// Up to [#VEIN_LIMIT] blocks of the same ore touching the origin (including diagonally), nearest first.
    private static List<Block> connected(Block origin, Material ore) {
        List<Block> found = new ArrayList<>();
        Set<Block> seen = new HashSet<>();
        Deque<Block> queue = new ArrayDeque<>();
        seen.add(origin);
        queue.add(origin);
        while (!queue.isEmpty() && found.size() < VEIN_LIMIT) {
            Block current = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        Block next = current.getRelative(dx, dy, dz);
                        if (next.getType() != ore || !seen.add(next)) continue;
                        found.add(next);
                        queue.add(next);
                        if (found.size() >= VEIN_LIMIT) return found;
                    }
                }
            }
        }
        return found;
    }

    // ------------------------------------------------------------------ Cleaving

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCleave(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof LivingEntity victim) || e.getEntity() instanceof Player) return;
        Player player = Effects.swingAttacker(e);
        if (player == null || !Runes.has(player.getInventory().getItemInMainHand(), Rune.CLEAVING)) return;
        if (wearsArmor(victim)) e.setDamage(e.getDamage() * CLEAVING_BONUS);
    }

    private static boolean wearsArmor(LivingEntity mob) {
        EntityEquipment gear = mob.getEquipment();
        if (gear == null) return false;
        for (ItemStack piece : gear.getArmorContents()) {
            if (piece != null && !piece.isEmpty()) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ Breadth

    @EventHandler
    public void onStartDig(PlayerInteractEvent e) {
        if (e.getAction() == Action.LEFT_CLICK_BLOCK) digFace.put(e.getPlayer().getUniqueId(), e.getBlockFace());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        digFace.remove(e.getPlayer().getUniqueId());
        Effects.modifier(e.getPlayer(), Attribute.STEP_HEIGHT, ASCENT_KEY, 0, AttributeModifier.Operation.ADD_NUMBER);
    }

    /// A Breadth shovel digs the 8 blocks around the one broken, in the plane of the face dug into. Each is
    /// broken as if by the player, so protection, durability and drops work as normal.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDig(BlockBreakEvent e) {
        if (widening) return;
        Player player = e.getPlayer();
        if (player.isSneaking() || !Tag.MINEABLE_SHOVEL.isTagged(e.getBlock().getType())) return;
        if (!Runes.has(player.getInventory().getItemInMainHand(), Rune.BREADTH)) return;
        BlockFace face = digFace.get(player.getUniqueId());
        if (face == null) return;
        List<Block> around = ArkenstonePickaxe.plane(e.getBlock(), face);
        widening = true;
        try {
            for (Block block : around) {
                if (!Runes.has(player.getInventory().getItemInMainHand(), Rune.BREADTH)) break; // the shovel broke
                Material type = block.getType();
                if (!Tag.MINEABLE_SHOVEL.isTagged(type) || type.getHardness() < 0
                        || block.getState(false) instanceof TileState) continue;
                player.breakBlock(block);
            }
        } finally {
            widening = false;
        }
    }

    // ------------------------------------------------------------------ Anor

    /// Cod and salmon come up cooked, and kelp dried. Runs after Déagol's Luck has chosen the catch, and
    /// before treasure is rolled (which takes cooked fish as readily as raw).
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onFishCooked(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(e.getCaught() instanceof Item caught)) return;
        if (!Runes.has(rod(e.getPlayer()), Rune.ANOR)) return;
        ItemStack catchStack = caught.getItemStack();
        Material cooked = COOKED.get(catchStack.getType());
        if (cooked != null) caught.setItemStack(catchStack.withType(cooked));
    }

    // ------------------------------------------------------------------ Ulmo (and Déagol's Luck)

    /// A fish may become treasure instead, so that treasure comes up about twice as often as it would: with
    /// the Rune of Ulmo, and again for a Fisherman (Déagol's Luck), so four times with both.
    /// (Vanilla treasure is 5% of catches in open water, and 2.1% more for each level of Luck of the Sea.)
    @EventHandler(ignoreCancelled = true)
    public void onFish(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(e.getCaught() instanceof Item caught)) return;
        if (!e.getHook().isInOpenWater() || !FISH.contains(caught.getItemStack().getType())) return;
        ItemStack rod = rod(e.getPlayer());
        int times = (Runes.has(rod, Rune.ULMO) ? 2 : 1)
                * (PlayerHeritage.has(e.getPlayer(), DeagolsLuck.ID) ? 2 : 1);
        if (times == 1) return;
        double treasure = 0.05 + 0.021 * rod.getEnchantmentLevel(Enchantment.LUCK_OF_THE_SEA);
        // Of the catches that weren't already treasure, this many more become treasure.
        double extra = (times - 1) * treasure / (1 - treasure);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (random.nextDouble() < extra) caught.setItemStack(treasure(random));
    }

    private static ItemStack rod(Player player) {
        ItemStack main = player.getInventory().getItemInMainHand();
        return main.getType() == Material.FISHING_ROD ? main : player.getInventory().getItemInOffHand();
    }

    /// One of the vanilla fishing treasures, enchanted and worn as vanilla makes them.
    private static ItemStack treasure(ThreadLocalRandom random) {
        Material type = TREASURE.get(random.nextInt(TREASURE.size()));
        ItemStack item = ItemStack.of(type);
        if (type == Material.BOW || type == Material.FISHING_ROD || type == Material.BOOK) {
            item = Bukkit.getItemFactory().enchantWithLevels(item, 30, true, random);
            if (item.getItemMeta() instanceof Damageable worn && type != Material.BOOK) {
                worn.setDamage((int) (type.getMaxDurability() * random.nextDouble(0, 0.25)));
                item.setItemMeta(worn);
            }
        }
        return item;
    }

    // ------------------------------------------------------------------ Seeking

    /// An arrow from a Seeking bow turns a little each tick toward the nearest monster it can see near or
    /// ahead along its path, until it lands or has flown for 3 seconds.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLoose(EntityShootBowEvent e) {
        if (!Runes.has(e.getBow(), Rune.SEEKING) || !(e.getProjectile() instanceof AbstractArrow arrow)) return;
        int[] ticks = {0};
        arrow.getScheduler().runAtFixedRate(plugin, task -> {
            if (!arrow.isValid() || arrow.isInBlock() || ++ticks[0] > SEEKING_TICKS) {
                task.cancel();
                return;
            }
            Vector velocity = arrow.getVelocity();
            double speed = velocity.length();
            if (speed < 0.1) return;
            Location from = arrow.getLocation();
            Vector heading = velocity.clone().multiply(1 / speed);
            double reach = Math.max(SEEKING_NEAR, speed * SEEKING_LOOKAHEAD_TICKS);
            LivingEntity target = null;
            Vector toTarget = null;
            double nearest = Double.MAX_VALUE;
            for (Entity entity : arrow.getNearbyEntities(reach, reach, reach)) {
                if (!(entity instanceof Enemy) || !(entity instanceof LivingEntity mob) || mob.isDead()) continue;
                Vector to = mob.getBoundingBox().getCenter().subtract(from.toVector());
                double distance = to.length();
                if (distance < 1e-3 || distance > reach || distance >= nearest) continue;
                double cos = to.dot(heading) / distance;
                if (cos <= 0) continue; // behind it
                if (distance > SEEKING_NEAR && cos < SEEKING_CONE) continue; // far off and too wide of the path
                // Don't bend into a wall toward a monster behind it.
                if (arrow.getWorld().rayTraceBlocks(from, to, distance, FluidCollisionMode.NEVER, true) != null) continue;
                nearest = distance;
                target = mob;
                toTarget = to;
            }
            if (target == null) return;
            Vector toward = toTarget.normalize();
            Vector turned = velocity.clone().normalize().multiply(1 - SEEKING_TURN).add(toward.multiply(SEEKING_TURN));
            arrow.setVelocity(turned.normalize().multiply(speed));
        }, null, 1L, 1L);
    }

    // ------------------------------------------------------------------ Aulë

    /// Every half minute, each Aulë item a player carries mends a little. Mending does the work of Aulë on
    /// its own, so the two don't add together.
    private void mend() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            ItemStack[] contents = player.getInventory().getContents();
            for (int slot = 0; slot < contents.length; slot++) {
                ItemStack item = contents[slot];
                if (item == null || item.isEmpty() || !Runes.has(item, Rune.AULE)
                        || item.getEnchantmentLevel(Enchantment.MENDING) > 0) continue;
                if (item.getItemMeta() instanceof Damageable worn && worn.getDamage() > 0) {
                    worn.setDamage(worn.getDamage() - 1);
                    item.setItemMeta(worn);
                    player.getInventory().setItem(slot, item);
                }
            }
        }
    }
}
