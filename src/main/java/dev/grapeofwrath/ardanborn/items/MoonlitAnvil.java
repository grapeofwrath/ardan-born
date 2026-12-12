package dev.grapeofwrath.ardanborn.items;

import dev.grapeofwrath.ardanborn.heritage.MoonlitEnchantments;
import dev.grapeofwrath.ardanborn.heritage.powers.loremaster.ScholarsAnvil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.view.AnvilView;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/// The anvil keeps what the moon gave. Vanilla cuts every enchantment it merges down to its maximum, so a
/// Fisherman's Efficiency VIII book would give Efficiency V, and a Smith's moonlit sword merged with a Sharpness
/// book would lose its moonlit level. While either input holds an enchantment above its maximum, each enchantment
/// the vanilla result kept takes the higher of the two levels instead (two equal levels above the maximum stay as
/// they are), and the cost is capped at 39 so it is never "Too Expensive". Vanilla still decides what may combine.
public final class MoonlitAnvil implements Listener {
    private static final int VANILLA_MAX_COST = 40;
    private static final int COST_CAP = 39;

    /// Runs after RecipeGuardListener, which may have cleared the result.
    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepare(PrepareAnvilEvent e) {
        AnvilView view = e.getView();
        AnvilInventory anvil = view.getTopInventory();
        ItemStack left = anvil.getFirstItem();
        ItemStack right = anvil.getSecondItem();
        boolean moonlit = MoonlitEnchantments.isAboveMax(left) || MoonlitEnchantments.isAboveMax(right);
        // A Loremaster's limit is lifted too, and set again on their lowered cost (ScholarsAnvil).
        if (!moonlit && !ScholarsAnvil.lifts(view.getPlayer())) {
            // Raised for an earlier moonlit item: back to vanilla, and too costly is too costly again.
            if (view.getMaximumRepairCost() != VANILLA_MAX_COST) {
                view.setMaximumRepairCost(VANILLA_MAX_COST);
                if (view.getRepairCost() >= VANILLA_MAX_COST) e.setResult(null);
            }
            return;
        }
        if (view.getMaximumRepairCost() != Integer.MAX_VALUE) {
            // Vanilla empties the result when the cost reaches its maximum, before this event: lift the maximum
            // and let the anvil work it out again next tick.
            view.setMaximumRepairCost(Integer.MAX_VALUE);
            if (isEmpty(e.getResult()) && !isEmpty(right)) {
                Bukkit.getScheduler().runTask(Effects.plugin(), () -> {
                    if (anvil.getFirstItem() != null) anvil.setFirstItem(anvil.getFirstItem());
                });
                return;
            }
        }
        ItemStack result = e.getResult();
        if (!moonlit || isEmpty(result)) return;
        result = result.clone();
        Map<Enchantment, Integer> leftLevels = levels(left);
        Map<Enchantment, Integer> rightLevels = levels(right);
        boolean book = result.getType() == Material.ENCHANTED_BOOK;
        for (Enchantment ench : MoonlitEnchantments.allEnchantments(result).keySet()) {
            int best = Math.max(leftLevels.getOrDefault(ench, 0), rightLevels.getOrDefault(ench, 0));
            if (best <= ench.getMaxLevel()) continue;
            if (book) result.editMeta(EnchantmentStorageMeta.class, meta -> meta.addStoredEnchant(ench, best, true));
            else result.addUnsafeEnchantment(ench, best);
        }
        e.setResult(result);
        view.setRepairCost(Math.min(view.getRepairCost(), COST_CAP));
    }

    private static Map<Enchantment, Integer> levels(@Nullable ItemStack item) {
        return isEmpty(item) ? Map.of() : MoonlitEnchantments.allEnchantments(item);
    }

    private static boolean isEmpty(@Nullable ItemStack item) {
        return item == null || item.isEmpty();
    }
}
