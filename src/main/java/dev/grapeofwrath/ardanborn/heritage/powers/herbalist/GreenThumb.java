package dev.grapeofwrath.ardanborn.heritage.powers.herbalist;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;

import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Herbalist: green things flourish in their care. */
public final class GreenThumb extends BasePower {
    private static final int RADIUS = 5;
    private static final int HEIGHT = 2;
    private static final double CROP_CHANCE = 0.05;
    private static final double SAPLING_CHANCE = 0.01;
    /// Plants that grow by age besides Tag.CROPS. The pitcher crop is two blocks tall and left alone.
    private static final Set<Material> EXTRA_PLANTS = EnumSet.of(
            Material.SWEET_BERRY_BUSH, Material.COCOA, Material.NETHER_WART);

    public GreenThumb() {
        super("green_thumb", "Green Thumb",
                "All that grows is glad of you. Crops, berries and saplings within 5 blocks grow much the faster.");
    }

    @Override
    public void tick(Player p) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Block center = p.getLocation().getBlock();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int y = -HEIGHT; y <= HEIGHT; y++) {
                for (int z = -RADIUS; z <= RADIUS; z++) {
                    Block block = center.getRelative(x, y, z);
                    Material type = block.getType();
                    if (Tag.SAPLINGS.isTagged(type)) {
                        if (random.nextDouble() < SAPLING_CHANCE) block.applyBoneMeal(BlockFace.UP);
                        continue;
                    }
                    if (type == Material.PITCHER_CROP) continue;
                    if (!Tag.CROPS.isTagged(type) && !EXTRA_PLANTS.contains(type)) continue;
                    if (!(block.getBlockData() instanceof Ageable crop)) continue;
                    if (crop.getAge() >= crop.getMaximumAge() || random.nextDouble() >= CROP_CHANCE) continue;
                    crop.setAge(crop.getAge() + 1);
                    block.setBlockData(crop);
                    block.getWorld().spawnParticle(Particle.HAPPY_VILLAGER,
                            block.getLocation().add(0.5, 0.5, 0.5), 2, 0.2, 0.2, 0.2, 0);
                }
            }
        }
    }
}
