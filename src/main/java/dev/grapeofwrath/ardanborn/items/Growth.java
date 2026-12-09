package dev.grapeofwrath.ardanborn.items;

import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.type.Sapling;

import java.util.concurrent.ThreadLocalRandom;

/// Hastened growth: Nenya's, and the Box of Lórien Earth's.
public final class Growth {
    /// How often saplings are hastened.
    public static final int PULSE_SECONDS = 5;
    /// Saplings above and below, for the search about a place.
    private static final int HEIGHT = 4;
    /// Vanilla: each random tick of a lit sapling grows it with a chance of 1 in 7.
    private static final double SAPLING_GROWTH = 1.0 / 7;
    /// Of a stage-1 sapling, bone meal grows a tree 45% of the time.
    private static final double BONE_MEAL_TREE = 0.45;
    private static final int SAPLING_LIGHT = 9;

    private Growth() {}

    /// The chance that a sapling grows once in a pulse, as vanilla's own random ticks give it: hastening it at
    /// this chance makes it grow twice as fast.
    private static double pulseChance(World world) {
        Integer speed = world.getGameRuleValue(GameRules.RANDOM_TICK_SPEED);
        double ticksPerBlock = (speed == null ? 3 : speed) * 20.0 * PULSE_SECONDS / 4096;
        return Math.min(1, ticksPerBlock * SAPLING_GROWTH);
    }

    /** Hastens every sapling within `radius` of a place, once. */
    public static void hastenSaplings(Location center, double radius) {
        World world = center.getWorld();
        double chance = pulseChance(world);
        int r = (int) Math.ceil(radius);
        int cx = center.getBlockX(), cy = center.getBlockY(), cz = center.getBlockZ();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > radius * radius || !world.isChunkLoaded((cx + x) >> 4, (cz + z) >> 4)) continue;
                for (int y = -HEIGHT; y <= HEIGHT; y++) {
                    Block block = world.getBlockAt(cx + x, cy + y, cz + z);
                    if (Tag.SAPLINGS.isTagged(block.getType())) hasten(block, chance, random);
                }
            }
        }
    }

    /** Hastens one sapling once, if it still is one. */
    public static void hastenSapling(Block block) {
        if (Tag.SAPLINGS.isTagged(block.getType())) {
            hasten(block, pulseChance(block.getWorld()), ThreadLocalRandom.current());
        }
    }

    /// Grows a sapling one step at `chance`, as a random tick would: from stage 0 to 1, or from 1 into a tree.
    /// Bone meal makes the tree only 45% of the time, so it is tried that much more often.
    private static void hasten(Block block, double chance, ThreadLocalRandom random) {
        if (block.getRelative(BlockFace.UP).getLightLevel() < SAPLING_LIGHT) return;
        if (block.getBlockData() instanceof Sapling sapling && sapling.getStage() < sapling.getMaximumStage()) {
            if (random.nextDouble() >= chance) return;
            sapling.setStage(sapling.getStage() + 1);
            block.setBlockData(sapling);
        } else if (random.nextDouble() < Math.min(1, chance / BONE_MEAL_TREE)) {
            block.applyBoneMeal(BlockFace.UP);
        }
    }

    /// After a crop grows, grows it once more, if it can.
    public static void growAgain(Block block) {
        Bukkit.getScheduler().runTask(Effects.plugin(), () -> {
            if (!(block.getBlockData() instanceof Ageable crop) || crop.getAge() >= crop.getMaximumAge()) return;
            crop.setAge(crop.getAge() + 1);
            block.setBlockData(crop);
        });
    }
}
