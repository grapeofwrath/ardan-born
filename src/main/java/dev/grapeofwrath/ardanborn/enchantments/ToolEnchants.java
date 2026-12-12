package dev.grapeofwrath.ardanborn.enchantments;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/// Lore-gathering, Ready Hand, Gravel-ward and Collier: the enchantments of the tool in the main hand. Deepdelver
/// is an attribute, kept up by [EnchantTicker].
public final class ToolEnchants implements Listener {
    /// Falling blocks Gravel-ward leaves alone: breaking them would waste them, or they aren't loose earth.
    private static final Set<Material> NOT_LOOSE = EnumSet.of(Material.ANVIL, Material.CHIPPED_ANVIL,
            Material.DAMAGED_ANVIL, Material.DRAGON_EGG, Material.SCAFFOLDING, Material.POINTED_DRIPSTONE,
            Material.SUSPICIOUS_SAND, Material.SUSPICIOUS_GRAVEL);
    private static final int GRAVEL_COLUMN = 64;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;
        ItemStack tool = player.getInventory().getItemInMainHand();
        Block block = event.getBlock();

        int lore = CustomEnchant.LORE_GATHERING.on(tool);
        if (lore > 0) {
            if (event.getExpToDrop() > 0) {
                event.setExpToDrop((int) Math.round(event.getExpToDrop() * (1 + Math.min(0.25 * lore, 2.0))));
            } else if (plain(block.getType()) && ThreadLocalRandom.current().nextDouble() < Math.min(0.02 * lore, 0.15)) {
                event.setExpToDrop(1);
            }
        }

        if (CustomEnchant.GRAVEL_WARD.on(tool) > 0) {
            // Break the loose column above at once, from the top down, before the block under it goes.
            List<Block> column = new ArrayList<>();
            Block above = block.getRelative(BlockFace.UP);
            while (column.size() < GRAVEL_COLUMN && loose(above.getType())) {
                column.add(above);
                above = above.getRelative(BlockFace.UP);
            }
            for (int i = column.size() - 1; i >= 0; i--) column.get(i).breakNaturally(tool, true);
        }
    }

    /// Collier first, so Ready Hand also takes the charcoal.
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;
        ItemStack tool = player.getInventory().getItemInMainHand();
        boolean ready = CustomEnchant.READY_HAND.on(tool) > 0;

        int collier = CustomEnchant.COLLIER.on(tool);
        if (collier > 0 && Tag.LOGS.isTagged(event.getBlockState().getType())
                && ThreadLocalRandom.current().nextDouble() < Math.min(0.10 * collier, 1.0)) {
            ItemStack charcoal = ItemStack.of(Material.CHARCOAL);
            Map<Integer, ItemStack> left = ready ? player.getInventory().addItem(charcoal) : Map.of(0, charcoal);
            for (ItemStack rest : left.values()) {
                event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation().toCenterLocation(), rest);
            }
        }

        if (!ready) return;
        for (Iterator<Item> it = event.getItems().iterator(); it.hasNext(); ) {
            Item drop = it.next();
            Map<Integer, ItemStack> left = player.getInventory().addItem(drop.getItemStack());
            if (left.isEmpty()) {
                it.remove();
            } else {
                drop.setItemStack(left.values().iterator().next());
            }
        }
    }

    /// Logs and the common stone of the Overworld and the Nether, for Lore-gathering's stray experience.
    private static boolean plain(Material type) {
        return Tag.LOGS.isTagged(type) || Tag.BASE_STONE_OVERWORLD.isTagged(type) || Tag.BASE_STONE_NETHER.isTagged(type);
    }

    private static boolean loose(Material type) {
        return type.hasGravity() && !NOT_LOOSE.contains(type);
    }
}
