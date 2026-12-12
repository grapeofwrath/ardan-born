package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Random;

/// What the full moon gives: enchantments beyond their vanilla maximum, on the Smith's work (Smith's Mark) and in
/// the Fisherman's books (Déagol's Luck). Each has its own table, and every enchantment in a table is as likely
/// as any other: only the level is weighted, lower likelier.
public final class MoonlitEnchantments {
    private MoonlitEnchantments() {}

    /// The Smith's: what the tools and weapons a player can craft may hold. An item draws only from those that
    /// fit it. Only enchantments with levels are here (no Silk Touch, Mending, Infinity…), since every one is
    /// rolled above its vanilla maximum.
    public static final List<Enchantment> SMITH = List.of(
            Enchantment.EFFICIENCY, Enchantment.FORTUNE, Enchantment.UNBREAKING,
            Enchantment.SHARPNESS, Enchantment.SMITE, Enchantment.BANE_OF_ARTHROPODS, Enchantment.KNOCKBACK,
            Enchantment.FIRE_ASPECT, Enchantment.SWEEPING_EDGE, Enchantment.LOOTING, Enchantment.LUNGE,
            Enchantment.DENSITY, Enchantment.BREACH, Enchantment.WIND_BURST,
            Enchantment.POWER, Enchantment.PUNCH, Enchantment.QUICK_CHARGE, Enchantment.PIERCING);

    /// The Fisherman's: armor, the trident that no one can craft, and the rod. Depth Strider is left out, as
    /// nothing above III does more.
    public static final List<Enchantment> FISHER = List.of(
            Enchantment.PROTECTION, Enchantment.FIRE_PROTECTION, Enchantment.FEATHER_FALLING,
            Enchantment.PROJECTILE_PROTECTION, Enchantment.BLAST_PROTECTION, Enchantment.RESPIRATION,
            Enchantment.FROST_WALKER, Enchantment.THORNS, Enchantment.SOUL_SPEED, Enchantment.SWIFT_SNEAK,
            Enchantment.IMPALING, Enchantment.LOYALTY, Enchantment.RIPTIDE,
            Enchantment.LURE, Enchantment.LUCK_OF_THE_SEA, Enchantment.UNBREAKING);

    /// Moonlit levels run from one above the vanilla maximum up to this many above it.
    public static final int LEVELS_ABOVE_MAX = 5;
    /// Lower tops where higher levels break the item or do nothing: Quick Charge above V can't load a crossbow,
    /// Lure that high stops fish biting, sneaking is at full speed by Swift Sneak V, and Depth Strider does no
    /// more above III.
    private static final Map<Enchantment, Integer> LEVEL_CAPS = Map.of(
            Enchantment.QUICK_CHARGE, 5, Enchantment.LURE, 5, Enchantment.SWIFT_SNEAK, 5,
            Enchantment.DEPTH_STRIDER, 3);

    /// Night of a full moon in the Overworld, with nothing between the player and the sky.
    public static boolean underFullMoon(Player p) {
        World world = p.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) return false;
        long time = world.getTime();
        if (time < 13000 || time > 23000) return false;
        if (Powers.moonPhase(world) != 0) return false; // phase 0 = full moon
        return p.getLocation().getBlock().getLightFromSky() == 15;
    }

    /// A moonlit level for an enchantment: one above its maximum up to [#LEVELS_ABOVE_MAX] above, lower levels
    /// likelier.
    public static int rollLevel(Random random, Enchantment enchantment) {
        int min = enchantment.getMaxLevel() + 1;
        int max = ceiling(enchantment);
        return min + pickWeighted(random, descendingWeights(max - min + 1));
    }

    /// The highest level the moon can give an enchantment: [#LEVELS_ABOVE_MAX] above its maximum, or lower where
    /// higher would break the item or do nothing.
    public static int ceiling(Enchantment enchantment) {
        return Math.min(enchantment.getMaxLevel() + LEVELS_ABOVE_MAX,
                LEVEL_CAPS.getOrDefault(enchantment, Integer.MAX_VALUE));
    }

    /// One enchantment from the Fisherman's table, each as likely as any other.
    public static Enchantment drawFisher(Random random) {
        return FISHER.get(random.nextInt(FISHER.size()));
    }

    /// Whether an item carries any enchantment above its vanilla maximum, on it or stored in it (a book).
    public static boolean isAboveMax(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return false;
        return aboveMaxCount(item) > 0;
    }

    /// How many of an item's enchantments (or a book's stored ones) are above their vanilla maximum.
    public static int aboveMaxCount(ItemStack item) {
        int count = 0;
        for (Map.Entry<Enchantment, Integer> entry : allEnchantments(item).entrySet()) {
            if (entry.getValue() > entry.getKey().getMaxLevel()) count++;
        }
        return count;
    }

    /// An item's enchantments, or a book's stored ones.
    public static Map<Enchantment, Integer> allEnchantments(ItemStack item) {
        if (item.getItemMeta() instanceof EnchantmentStorageMeta book && book.hasStoredEnchants()) {
            return book.getStoredEnchants();
        }
        return item.getEnchantments();
    }

    /// The index of one entry, each as likely as its weight.
    public static int pickWeighted(Random random, int[] weights) {
        int total = 0;
        for (int w : weights) total += w;
        int roll = random.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) return i;
        }
        return weights.length - 1;
    }

    /// Weights n, n-1 … 1, so the lowest level is likeliest. E.g. Fortune IV–VIII: IV is 5 times as likely as VIII.
    public static int[] descendingWeights(int n) {
        int[] weights = new int[n];
        for (int i = 0; i < n; i++) weights[i] = n - i;
        return weights;
    }
}
