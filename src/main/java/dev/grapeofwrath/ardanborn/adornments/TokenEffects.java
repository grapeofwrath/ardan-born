package dev.grapeofwrath.ardanborn.adornments;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.Growth;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Boat;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.entity.Spider;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDispenseLootEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/// What the tokens do.
final class TokenEffects implements Listener {
    private static final double LESS_SPIDER = 0.5;
    private static final int FLEE_TICKS = 60;
    private static final double FLEE_DISTANCE = 8;
    private static final NamespacedKey SAPLINGS_KEY = Keys.key("lorien_saplings");
    private static final double BONE_MEAL_CHANCE = 0.25;
    private static final double SECOND_REWARD_CHANCE = 0.2;
    private static final int WEAVING_TICKS = 60;
    private static final int BOAT_BAIT_TICKS = 100;
    private static final double MORE_HONEY = 1;
    private static final Set<Material> SWEET = EnumSet.of(Material.HONEY_BOTTLE, Material.PUMPKIN_PIE);
    /// A slice of cake: 2 hunger and 0.4 saturation.
    private static final int CAKE_FOOD = 2;
    private static final float CAKE_SATURATION = 0.4f;
    private static final double KEPT_EXPERIENCE = 0.5;
    /// Leaves, the sapling they drop, and vanilla's chance of it (without Fortune).
    private record Leaf(Material sapling, double chance, boolean apples) {}
    private static final Map<Material, Leaf> LEAVES = Map.ofEntries(
            Map.entry(Material.OAK_LEAVES, new Leaf(Material.OAK_SAPLING, 0.05, true)),
            Map.entry(Material.DARK_OAK_LEAVES, new Leaf(Material.DARK_OAK_SAPLING, 0.05, true)),
            Map.entry(Material.SPRUCE_LEAVES, new Leaf(Material.SPRUCE_SAPLING, 0.05, false)),
            Map.entry(Material.BIRCH_LEAVES, new Leaf(Material.BIRCH_SAPLING, 0.05, false)),
            Map.entry(Material.JUNGLE_LEAVES, new Leaf(Material.JUNGLE_SAPLING, 0.025, false)),
            Map.entry(Material.ACACIA_LEAVES, new Leaf(Material.ACACIA_SAPLING, 0.05, false)),
            Map.entry(Material.CHERRY_LEAVES, new Leaf(Material.CHERRY_SAPLING, 0.05, false)),
            Map.entry(Material.PALE_OAK_LEAVES, new Leaf(Material.PALE_OAK_SAPLING, 0.05, false)),
            Map.entry(Material.AZALEA_LEAVES, new Leaf(Material.AZALEA, 0.05, false)),
            Map.entry(Material.FLOWERING_AZALEA_LEAVES, new Leaf(Material.FLOWERING_AZALEA, 0.05, false)));
    private static final double APPLE_CHANCE = 0.005;

    private final Plugin plugin;
    /// Spiders put to flight by the Star-glass, and the tick until which they leave its bearer be.
    private final Map<UUID, Integer> fleeing = new HashMap<>();
    /// The tick in which each player last bit into a cake.
    private final Map<UUID, Integer> cake = new HashMap<>();

    TokenEffects(Plugin plugin) {
        this.plugin = plugin;
    }

    void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!Adornments.wears(player, Adornment.BROOCH_OF_BOMBADIL)) continue;
                player.addPotionEffect(new PotionEffect(PotionEffectType.WEAVING, WEAVING_TICKS, 0, true, false, true));
                player.setFreezeTicks(0);
            }
        }, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(plugin, this::hastenPlanted,
                Growth.PULSE_SECONDS * 20L, Growth.PULSE_SECONDS * 20L);
    }

    // ------------------------------------------------------------------ Star-glass of Eärendil

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBite(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Spider spider) || !(event.getEntity() instanceof Player player)
                || !Adornments.wears(player, Adornment.STAR_GLASS_OF_EARENDIL)) return;
        event.setDamage(event.getDamage() * ItemPower.reduction(Adornment.STAR_GLASS_OF_EARENDIL.id(), LESS_SPIDER));
        fleeing.put(spider.getUniqueId(), Bukkit.getCurrentTick() + FLEE_TICKS);
        spider.setTarget(null);
        Vector away = spider.getLocation().toVector().subtract(player.getLocation().toVector()).setY(0);
        if (away.lengthSquared() < 1.0e-4) away = new Vector(1, 0, 0);
        Location refuge = spider.getLocation().add(away.normalize().multiply(FLEE_DISTANCE));
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (spider.isValid()) spider.getPathfinder().moveTo(refuge, 1.3);
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpiderTarget(EntityTargetLivingEntityEvent event) {
        Integer until = fleeing.get(event.getEntity().getUniqueId());
        if (until == null) return;
        if (until <= Bukkit.getCurrentTick()) {
            fleeing.remove(event.getEntity().getUniqueId());
            return;
        }
        if (event.getTarget() instanceof Player) event.setCancelled(true);
    }

    // ------------------------------------------------------------------ Box of Lórien Earth

    /// Saplings planted by a wearer are written on their chunk, so that they keep growing faster when the
    /// planter is far off or gone.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlant(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (!Tag.SAPLINGS.isTagged(block.getType()) || !Adornments.wears(event.getPlayer(), Adornment.BOX_OF_LORIEN_EARTH)) return;
        PersistentDataContainer pdc = block.getChunk().getPersistentDataContainer();
        long[] planted = pdc.getOrDefault(SAPLINGS_KEY, PersistentDataType.LONG_ARRAY, new long[0]);
        long[] more = Arrays.copyOf(planted, planted.length + 1);
        more[planted.length] = block.getBlockKey();
        pdc.set(SAPLINGS_KEY, PersistentDataType.LONG_ARRAY, more);
    }

    private void hastenPlanted() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                PersistentDataContainer pdc = chunk.getPersistentDataContainer();
                long[] planted = pdc.get(SAPLINGS_KEY, PersistentDataType.LONG_ARRAY);
                if (planted == null) continue;
                List<Long> still = new ArrayList<>();
                for (long key : planted) {
                    Block block = world.getBlockAtKey(key);
                    if (!Tag.SAPLINGS.isTagged(block.getType())) continue; // grown, or gone
                    Growth.hastenSapling(block);
                    if (Tag.SAPLINGS.isTagged(block.getType())) still.add(key);
                }
                if (still.isEmpty()) pdc.remove(SAPLINGS_KEY);
                else if (still.size() != planted.length) {
                    pdc.set(SAPLINGS_KEY, PersistentDataType.LONG_ARRAY,
                            still.stream().mapToLong(Long::longValue).toArray());
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBoneMeal(BlockFertilizeEvent event) {
        Player player = event.getPlayer();
        if (player == null || player.getGameMode() == GameMode.CREATIVE
                || !Adornments.wears(player, Adornment.BOX_OF_LORIEN_EARTH)
                || !ItemPower.roll(Adornment.BOX_OF_LORIEN_EARTH.id(), BONE_MEAL_CHANCE)) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) player.give(ItemStack.of(Material.BONE_MEAL));
        });
    }

    // ------------------------------------------------------------------ Key of Thráin

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVault(BlockDispenseLootEvent event) {
        Player player = event.getPlayer();
        if (player == null || event.getBlock().getType() != Material.VAULT
                || !Adornments.wears(player, Adornment.KEY_OF_THRAIN)
                || !ItemPower.roll(Adornment.KEY_OF_THRAIN.id(), SECOND_REWARD_CHANCE)) return;
        List<ItemStack> loot = new ArrayList<>(event.getDispensedLoot());
        for (ItemStack item : event.getDispensedLoot()) loot.add(item.clone());
        event.setDispensedLoot(loot);
    }

    // ------------------------------------------------------------------ Brooch of Bombadil

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onThorn(EntityDamageByBlockEvent event) {
        if (event.getEntity() instanceof Player player && event.getDamager() != null
                && event.getDamager().getType() == Material.SWEET_BERRY_BUSH
                && Adornments.wears(player, Adornment.BROOCH_OF_BOMBADIL)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFreeze(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FREEZE && event.getEntity() instanceof Player player
                && Adornments.wears(player, Adornment.BROOCH_OF_BOMBADIL)) event.setCancelled(true);
    }

    // ------------------------------------------------------------------ Acorn of Fangorn

    /// The leaves' sapling and apple are rolled a second time, at vanilla's chances.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLeaves(BlockDropItemEvent event) {
        Leaf leaf = LEAVES.get(event.getBlockState().getType());
        Player player = event.getPlayer();
        if (leaf == null || player.getGameMode() == GameMode.CREATIVE
                || !Adornments.wears(player, Adornment.ACORN_OF_FANGORN)) return;
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (tool.getType() == Material.SHEARS || tool.containsEnchantment(Enchantment.SILK_TOUCH)) return;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location at = event.getBlock().getLocation().add(0.5, 0.5, 0.5);
        if (ItemPower.roll(Adornment.ACORN_OF_FANGORN.id(), leaf.chance())) {
            at.getWorld().dropItemNaturally(at, ItemStack.of(leaf.sapling()));
        }
        if (leaf.apples() && random.nextDouble() < ItemPower.chance(Adornment.ACORN_OF_FANGORN.id(), APPLE_CHANCE)) {
            at.getWorld().dropItemNaturally(at, ItemStack.of(Material.APPLE));
        }
    }

    // ------------------------------------------------------------------ Ferry-bell of Bucklebury

    /// After any bait, so the two add together.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCast(PlayerFishEvent event) {
        Player player = event.getPlayer();
        if (event.getState() != PlayerFishEvent.State.FISHING || !(player.getVehicle() instanceof Boat)
                || !Adornments.wears(player, Adornment.FERRY_BELL_OF_BUCKLEBURY)) return;
        FishHook hook = event.getHook();
        int sooner = (int) Math.round(ItemPower.amount(Adornment.FERRY_BELL_OF_BUCKLEBURY.id(), BOAT_BAIT_TICKS));
        int min = Math.max(20, hook.getMinWaitTime() - sooner);
        hook.setWaitTime(min, Math.max(min + 20, hook.getMaxWaitTime() - sooner));
    }

    // ------------------------------------------------------------------ Honey-pot of Beorn

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCake(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null) return;
        if (block.getType() == Material.CAKE || Tag.CANDLE_CAKES.isTagged(block.getType())) {
            cake.put(event.getPlayer().getUniqueId(), Bukkit.getCurrentTick());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        int before = player.getFoodLevel();
        int gained = event.getFoodLevel() - before;
        if (gained <= 0 || !Adornments.wears(player, Adornment.HONEY_POT_OF_BEORN)) return;
        ItemStack item = event.getItem();
        float saturation;
        if (item != null && SWEET.contains(item.getType()) && !CustomItems.isCustom(item)) {
            FoodProperties food = item.getData(DataComponentTypes.FOOD);
            saturation = food == null ? 0 : food.saturation();
        } else if (item == null && cake.getOrDefault(player.getUniqueId(), -1) == Bukkit.getCurrentTick()) {
            gained = CAKE_FOOD;
            saturation = CAKE_SATURATION;
        } else {
            return;
        }
        double more = ItemPower.amount(Adornment.HONEY_POT_OF_BEORN.id(), MORE_HONEY);
        event.setFoodLevel(Math.min(20, event.getFoodLevel() + (int) Math.round(gained * more)));
        float extra = (float) (saturation * more);
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && !player.isDead()) {
                player.setSaturation(Math.min(player.getFoodLevel(), player.getSaturation() + extra));
            }
        });
    }

    // ------------------------------------------------------------------ Key of Bag End

    /// Half the experience that death would take is given back on respawning.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        if (event.getKeepLevel() || !Adornments.wears(player, Adornment.KEY_OF_BAG_END)) return;
        int kept = (int) Math.round(player.calculateTotalExperiencePoints()
                * ItemPower.amount(Adornment.KEY_OF_BAG_END.id(), KEPT_EXPERIENCE));
        event.setNewLevel(0);
        event.setNewExp(kept);
        event.setNewTotalExp(kept);
    }
}
