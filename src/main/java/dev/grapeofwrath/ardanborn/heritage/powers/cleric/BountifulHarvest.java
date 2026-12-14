package dev.grapeofwrath.ardanborn.heritage.powers.cleric;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.inventory.ItemStack;

import java.util.EnumSet;
import java.util.ListIterator;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/// Cleric: the fields give back more than was sown. Ripe crops they break or pick drop half as much
/// produce again. Seeds are left as they are.
public final class BountifulHarvest extends BasePower {
    public static final String ID = "bountiful_harvest";
    private static final double EXTRA = 0.5;
    private static final double MOONLIT_EXTRA = 1.0;
    /// Crops that are only harvested ripe: an Ageable block at its maximum age.
    private static final Set<Material> CROPS = EnumSet.of(Material.WHEAT, Material.CARROTS, Material.POTATOES,
            Material.BEETROOTS, Material.NETHER_WART, Material.COCOA);
    // Melons and pumpkins are left out: a placed one can't be told from a grown one, so breaking and placing
    // a pumpkin again would make more pumpkins without end.
    /// What is raised. Seeds, and a carrot or potato's poisonous twin, are not.
    private static final Set<Material> PRODUCE = EnumSet.of(Material.WHEAT, Material.CARROT, Material.POTATO,
            Material.BEETROOT, Material.NETHER_WART, Material.COCOA_BEANS, Material.SWEET_BERRIES, Material.GLOW_BERRIES);

    public BountifulHarvest() {
        super(ID, "Bountiful Harvest",
                "The fields reward those who tend them. Ripe crops that you gather give half as much again.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(BlockDropItemEvent.class, BlockDropItemEvent::getPlayer, (p, e) -> {
            if (!ripe(e.getBlockState())) return;
            double extra = extra(p);
            for (Item item : e.getItems()) {
                ItemStack stack = item.getItemStack();
                if (!PRODUCE.contains(stack.getType())) continue;
                stack.setAmount(raised(stack.getAmount(), stack.getMaxStackSize(), extra));
                item.setItemStack(stack);
            }
        });
        // Sweet berries and glow berries, picked with a right-click.
        hooks.onActive(PlayerHarvestBlockEvent.class, PlayerHarvestBlockEvent::getPlayer, (p, e) -> {
            double extra = extra(p);
            ListIterator<ItemStack> drops = e.getItemsHarvested().listIterator();
            while (drops.hasNext()) {
                ItemStack stack = drops.next();
                if (PRODUCE.contains(stack.getType())) {
                    drops.set(stack.asQuantity(raised(stack.getAmount(), stack.getMaxStackSize(), extra)));
                }
            }
        });
    }

    private static boolean ripe(BlockState state) {
        return CROPS.contains(state.getType()) && state.getBlockData() instanceof Ageable crop
                && crop.getAge() >= crop.getMaximumAge();
    }

    /// Half as much again, or under the full moon (Moonlit Harvest) twice as much.
    private static double extra(Player p) {
        return MoonlitHarvest.active(p) ? MOONLIT_EXTRA : EXTRA;
    }

    /// The amount raised by `extra`, with any part counted by chance: at half again, 1 becomes 1 or 2.
    private static int raised(int amount, int max, double extra) {
        double raised = amount * (1 + extra);
        int whole = (int) raised;
        if (ThreadLocalRandom.current().nextDouble() < raised - whole) whole++;
        return Math.min(whole, max);
    }
}
