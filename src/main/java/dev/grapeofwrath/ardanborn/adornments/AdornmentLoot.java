package dev.grapeofwrath.ardanborn.adornments;

import dev.grapeofwrath.ardanborn.items.rings.RingBearer;
import org.bukkit.Material;
import org.bukkit.entity.Breeze;
import org.bukkit.entity.ElderGuardian;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Evoker;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.PiglinBrute;
import org.bukkit.entity.Raider;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.SkeletonHorse;
import org.bukkit.entity.Vindicator;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Wither;
import org.bukkit.entity.WitherSkeleton;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseLootEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/// Where adornments are found: in every loot chest of the world (those that hold Rings of Power too), most often
/// in the treasure chests of great structures; in the vaults of trial chambers, in suspicious sand and gravel,
/// and on strong mobs slain by players.
public final class AdornmentLoot implements Listener {
    /// The treasure chests of great structures.
    private static final double TREASURE = 0.20;
    /// Every other loot chest: villages, ruined portals, dungeons, mineshafts, corridors and the like, which are
    /// many.
    private static final double CHEST = 0.10;
    private static final double VAULT = 0.20;
    private static final double OMINOUS_VAULT = 0.25;
    /// Each brushed block; a site has many.
    private static final double ARCHAEOLOGY = 0.06;
    private static final double DRAGON = 1.0;
    private static final double WITHER = 0.75;
    /// Elder guardians (three to a monument) and Wardens.
    private static final double GREAT_MOB = 0.50;
    /// Piglin brutes and lone evokers: they never spawn again where they were.
    private static final double MOB = 0.12;
    /// A skeleton horse trap, struck by lightning in a storm.
    private static final double HORSEMAN = 0.15;
    /// Patrols come often.
    private static final double PATROL_LEADER = 0.10;
    /// Vindicators of the mansions, and breezes, whose trial spawners wait long between waves.
    private static final double LESSER = 0.05;
    /// Wither skeletons are easily farmed.
    private static final double WITHER_SKELETON = 0.02;
    /// Treasure chests; any other table under `chests/` has [#CHEST].
    private static final Set<String> TREASURES = Set.of(
            "chests/woodland_mansion", "chests/buried_treasure", "chests/desert_pyramid", "chests/jungle_temple",
            "chests/shipwreck_treasure", "chests/pillager_outpost", "chests/igloo_chest",
            "chests/underwater_ruin_big", "chests/end_city_treasure", "chests/ancient_city",
            "chests/stronghold_library", "chests/bastion_treasure");
    private static final Map<String, Double> VAULTS = Map.of(
            "chests/trial_chambers/reward", VAULT, "chests/trial_chambers/reward_ominous", OMINOUS_VAULT);

    /// The chance of an adornment in a chest of this table. The bonus chest is no find, and the vaults' tables
    /// are left to [#onVault].
    private static double chest(String table) {
        if (!table.startsWith("chests/") || table.equals("chests/spawn_bonus_chest")
                || table.startsWith("chests/trial_chambers/reward")) return 0;
        return TREASURES.contains(table) ? TREASURE : CHEST;
    }

    private static boolean roll(double chance) {
        return ThreadLocalRandom.current().nextDouble() < chance;
    }

    private static ItemStack any() {
        Adornment[] all = Adornment.values();
        return all[ThreadLocalRandom.current().nextInt(all.length)].create();
    }

    @EventHandler(ignoreCancelled = true)
    public void onChest(LootGenerateEvent event) {
        if (roll(chest(event.getLootTable().getKey().getKey()))) event.getLoot().add(any());
    }

    /// Vaults dispense their loot rather than fill a chest.
    @EventHandler(ignoreCancelled = true)
    public void onVault(BlockDispenseLootEvent event) {
        LootTable table = event.getLootTable();
        if (table == null || !roll(VAULTS.getOrDefault(table.getKey().getKey(), 0.0))) return;
        List<ItemStack> loot = new ArrayList<>(event.getDispensedLoot());
        loot.add(any());
        event.setDispensedLoot(loot);
    }

    /// Brushing raises no loot event, but the find is dropped when the brushing is done: suspicious sand or
    /// gravel turns to plain, by a player.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrushed(BlockDropItemEvent event) {
        Material was = event.getBlockState().getType();
        if (was != Material.SUSPICIOUS_SAND && was != Material.SUSPICIOUS_GRAVEL) return;
        if (!roll(ARCHAEOLOGY)) return;
        event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation().toCenterLocation(), any());
    }

    @EventHandler(ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        // The servants sent by a ring leave nothing behind.
        if (mob.getKiller() == null || mob.getPersistentDataContainer().has(RingBearer.SERVANT)) return;
        if (roll(chance(mob))) event.getDrops().add(any());
    }

    private static double chance(LivingEntity mob) {
        return switch (mob) {
            case EnderDragon _ -> DRAGON;
            case Wither _ -> WITHER;
            case ElderGuardian _, Warden _ -> GREAT_MOB;
            case WitherSkeleton _ -> WITHER_SKELETON;
            case Skeleton skeleton -> skeleton.getVehicle() instanceof SkeletonHorse ? HORSEMAN : 0;
            case PiglinBrute _ -> MOB;
            case Breeze _ -> LESSER;
            case Evoker evoker -> evoker.getRaid() == null ? MOB : 0;
            case Vindicator vindicator -> vindicator.getRaid() == null ? LESSER : 0;
            case Raider raider -> raider.isPatrolLeader() && raider.getRaid() == null ? PATROL_LEADER : 0;
            default -> 0;
        };
    }
}
