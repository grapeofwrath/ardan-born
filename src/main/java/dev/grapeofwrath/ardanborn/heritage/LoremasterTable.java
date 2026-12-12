package dev.grapeofwrath.ardanborn.heritage;

import dev.grapeofwrath.ardanborn.enchantments.CustomEnchant;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Enchantable;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.keys.tags.EnchantmentTagKeys;
import io.papermc.paper.registry.set.RegistryKeySet;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.enchantments.EnchantmentOffer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/// The enchanting table as a Loremaster reads it. Their offers are rolled here, not by vanilla, by the same
/// rules: so the whole of each offer can be shown before it is taken (Foreknowledge), the Loremaster's own
/// enchantments can join the pool (Lore of the Wise), and what is taken is exactly what was shown, since the
/// roll is made again from the same seed when they enchant.
///
/// The rules are vanilla's: the offer's cost, raised by the item's enchantability and a ±15% spread, picks every
/// enchantment that has a level for it; one is drawn by weight, and more may follow, each less likely, none
/// clashing with the last. A book keeps one fewer.
public final class LoremasterTable {
    public static final String FOREKNOWLEDGE = "foreknowledge";
    public static final String LORE_OF_THE_WISE = "lore_of_the_wise";

    private LoremasterTable() {}

    /// The player's offers are ours to roll.
    public static boolean reads(Player player) {
        return PlayerHeritage.has(player, FOREKNOWLEDGE) || PlayerHeritage.has(player, LORE_OF_THE_WISE);
    }

    /// What offer `slot` (0 to 2) of cost `cost` gives `item`, for a table with the given seed. Ordered as drawn.
    public static Map<Enchantment, Integer> roll(Player player, ItemStack item, int seed, int slot, int cost) {
        Map<Enchantment, Integer> chosen = new LinkedHashMap<>();
        Enchantable enchantable = item.getData(DataComponentTypes.ENCHANTABLE);
        if (enchantable == null || enchantable.value() <= 0 || cost <= 0) return chosen;
        Random random = new Random((long) seed + slot);
        int quality = enchantable.value() / 4 + 1;
        int level = cost + 1 + random.nextInt(quality) + random.nextInt(quality);
        float spread = (random.nextFloat() + random.nextFloat() - 1.0f) * 0.15f;
        level = Math.max(1, Math.round(level + level * spread));

        List<Choice> available = available(item, level, pool(player));
        List<Choice> drawn = new ArrayList<>();
        if (!available.isEmpty()) {
            drawn.add(draw(random, available));
            while (random.nextInt(50) <= level) {
                Enchantment last = drawn.getLast().enchantment();
                available.removeIf(c -> c.enchantment().equals(last) || c.enchantment().conflictsWith(last)
                        || last.conflictsWith(c.enchantment()));
                if (available.isEmpty()) break;
                drawn.add(draw(random, available));
                level /= 2;
            }
        }
        if (item.getType() == Material.BOOK && drawn.size() > 1) drawn.remove(random.nextInt(drawn.size()));
        for (Choice choice : drawn) chosen.put(choice.enchantment(), choice.level());
        return chosen;
    }

    /// The offers as the table shows them now, each rolled, with its hint set to the enchantment at `turn`
    /// (counting round): the same costs, so nothing but the hint changes. An offer with nothing in it is empty.
    public static EnchantmentOffer[] offers(Player player, ItemStack item, int seed, EnchantmentOffer[] shown, int turn) {
        EnchantmentOffer[] offers = new EnchantmentOffer[shown.length];
        for (int slot = 0; slot < shown.length; slot++) {
            EnchantmentOffer offer = shown[slot];
            if (offer == null) continue;
            List<Map.Entry<Enchantment, Integer>> rolled = new ArrayList<>(roll(player, item, seed, slot, offer.getCost()).entrySet());
            if (rolled.isEmpty()) continue;
            Map.Entry<Enchantment, Integer> hint = rolled.get(Math.floorMod(turn, rolled.size()));
            offers[slot] = new EnchantmentOffer(hint.getKey(), hint.getValue(), offer.getCost());
        }
        return offers;
    }

    private record Choice(Enchantment enchantment, int level, int weight) {}

    private static Collection<Enchantment> pool(Player player) {
        var registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
        List<Enchantment> pool = new ArrayList<>();
        for (TypedKey<Enchantment> key : registry.getTag(EnchantmentTagKeys.IN_ENCHANTING_TABLE).values()) {
            pool.add(registry.getOrThrow(key));
        }
        if (PlayerHeritage.has(player, LORE_OF_THE_WISE)) {
            for (CustomEnchant each : CustomEnchant.values()) {
                if (ItemPower.enabled(each.id())) pool.add(each.enchantment());
            }
        }
        return pool;
    }

    private static List<Choice> available(ItemStack item, int level, Collection<Enchantment> pool) {
        boolean book = item.getType() == Material.BOOK;
        List<Choice> found = new ArrayList<>();
        for (Enchantment enchantment : pool) {
            if (!book && !primary(enchantment, item)) continue;
            for (int lvl = enchantment.getMaxLevel(); lvl >= enchantment.getStartLevel(); lvl--) {
                if (level >= enchantment.getMinModifiedCost(lvl) && level <= enchantment.getMaxModifiedCost(lvl)) {
                    found.add(new Choice(enchantment, lvl, enchantment.getWeight()));
                    break;
                }
            }
        }
        return found;
    }

    private static boolean primary(Enchantment enchantment, ItemStack item) {
        if (!enchantment.canEnchantItem(item)) return false;
        @Nullable RegistryKeySet<ItemType> primary = enchantment.getPrimaryItems();
        return primary == null || primary.contains(TypedKey.create(RegistryKey.ITEM, item.getType().getKey()));
    }

    private static Choice draw(Random random, List<Choice> choices) {
        int total = 0;
        for (Choice choice : choices) total += choice.weight();
        int pick = random.nextInt(Math.max(1, total));
        for (Choice choice : choices) {
            pick -= choice.weight();
            if (pick < 0) return choice;
        }
        return choices.getLast();
    }
}
