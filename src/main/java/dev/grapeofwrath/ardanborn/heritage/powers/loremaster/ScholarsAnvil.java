package dev.grapeofwrath.ardanborn.heritage.powers.loremaster;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.MoonlitEnchantments;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.Notices;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.view.AnvilView;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/// Loremaster: under a full moon, two equal enchantments at or above their maximum join at the anvil into one level
/// higher, up to [MoonlitEnchantments#ceiling]; Purpur's own `allow-higher-enchants-levels` can stay off, so no one
/// else can. Now and then the moon asks nothing for the work. The anvil's "Too Expensive" limit is lifted for them
/// by [dev.grapeofwrath.ardanborn.items.MoonlitAnvil], and set again here when nothing was raised.
public final class ScholarsAnvil extends BasePower {
    public static final String ID = "scholars_anvil";
    private static final int VANILLA_MAX_COST = 40;
    private static final int COST_CAP = 39;
    private static final double FREE_CHANCE = 0.15;
    private static final int RESULT_SLOT = 2;

    public ScholarsAnvil() {
        super("scholars_anvil", "Scholar's Anvil",
                "Beneath the full moon the wise may work what others cannot. On the night of a full moon, under the open sky, two equal enchantments at their greatest level or above join at your anvil into one level higher, up to 5 above the greatest; and 15% of the time the moon asks nothing for the work.");
    }

    /// The anvil's limit is lifted for this player tonight, to be set again when nothing was raised.
    public static boolean lifts(HumanEntity who) {
        return who instanceof Player player && PlayerHeritage.has(player, ID) && MoonlitEnchantments.underFullMoon(player);
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PrepareAnvilEvent.class, EventPriority.HIGHEST, false,
                e -> e.getView().getPlayer() instanceof Player p ? p : null,
                (player, e) -> {
                    if (!MoonlitEnchantments.underFullMoon(player)) return;
                    ItemStack result = e.getResult();
                    if (result == null || result.isEmpty()) return;
                    AnvilView view = e.getView();
                    AnvilInventory anvil = view.getTopInventory();
                    ItemStack raised = raise(anvil.getFirstItem(), anvil.getSecondItem(), result);
                    if (raised != null) {
                        e.setResult(raised);
                        view.setRepairCost(Math.min(view.getRepairCost(), COST_CAP));
                    } else if (view.getRepairCost() >= VANILLA_MAX_COST
                            && !MoonlitEnchantments.isAboveMax(anvil.getFirstItem())
                            && !MoonlitEnchantments.isAboveMax(anvil.getSecondItem())) {
                        e.setResult(null);
                    }
                });
        hooks.onActive(InventoryClickEvent.class,
                e -> e.getWhoClicked() instanceof Player p ? p : null,
                (player, e) -> {
                    if (!(e.getView() instanceof AnvilView view) || e.getRawSlot() != RESULT_SLOT) return;
                    if (!MoonlitEnchantments.underFullMoon(player)) return;
                    AnvilInventory anvil = view.getTopInventory();
                    ItemStack result = e.getCurrentItem();
                    if (result == null || result.isEmpty() || !wasRaised(anvil.getFirstItem(), anvil.getSecondItem(), result)) return;
                    int cost = view.getRepairCost();
                    // Creative players pay nothing anyway; and one who can't pay can't take it.
                    if (player.getGameMode() == GameMode.CREATIVE || cost <= 0 || player.getLevel() < cost) return;
                    if (ThreadLocalRandom.current().nextDouble() >= FREE_CHANCE) return;
                    Location at = anvil.getLocation();
                    player.getScheduler().run(Effects.plugin(), _ -> {
                        ItemStack left = anvil.getFirstItem();
                        if (left != null && !left.isEmpty()) return; // not taken after all
                        player.giveExpLevels(cost);
                        if (at != null) at.getWorld().strikeLightningEffect(at);
                        Notices.actionBar(player, Component.text("The moon looks kindly on your work, and asks nothing for it.",
                                NamedTextColor.AQUA));
                    }, null);
                });
    }

    /// The result with every equal pair at or above its maximum one level higher, or null if none could rise.
    private static @Nullable ItemStack raise(@Nullable ItemStack left, @Nullable ItemStack right, ItemStack result) {
        Map<Enchantment, Integer> a = levels(left);
        Map<Enchantment, Integer> b = levels(right);
        ItemStack raised = result.clone();
        boolean book = raised.getType() == Material.ENCHANTED_BOOK;
        boolean any = false;
        for (Enchantment ench : MoonlitEnchantments.allEnchantments(result).keySet()) {
            int level = a.getOrDefault(ench, 0);
            if (level != b.getOrDefault(ench, 0) || ench.getMaxLevel() <= 1 || level < ench.getMaxLevel()) continue;
            int next = level + 1;
            if (next > MoonlitEnchantments.ceiling(ench)) continue;
            if (book) raised.editMeta(EnchantmentStorageMeta.class, meta -> meta.addStoredEnchant(ench, next, true));
            else raised.addUnsafeEnchantment(ench, next);
            any = true;
        }
        return any ? raised : null;
    }

    /// Whether the result holds an enchantment higher than either input does: the moon's work.
    private static boolean wasRaised(@Nullable ItemStack left, @Nullable ItemStack right, ItemStack result) {
        Map<Enchantment, Integer> a = levels(left);
        Map<Enchantment, Integer> b = levels(right);
        for (Map.Entry<Enchantment, Integer> entry : MoonlitEnchantments.allEnchantments(result).entrySet()) {
            Enchantment ench = entry.getKey();
            int before = Math.max(a.getOrDefault(ench, 0), b.getOrDefault(ench, 0));
            if (entry.getValue() > before && entry.getValue() > ench.getMaxLevel()) return true;
        }
        return false;
    }

    private static Map<Enchantment, Integer> levels(@Nullable ItemStack item) {
        return item == null || item.isEmpty() ? Map.of() : MoonlitEnchantments.allEnchantments(item);
    }
}
