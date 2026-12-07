package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/// What the full moon gives: enchantments beyond their vanilla maximum, on the Smith's work (Smith's Mark) and in
/// the Fisherman's books (Déagol's Luck).
public final class MoonlitEnchantments {
    private MoonlitEnchantments() {}

    /// The moonlit enchantments and how likely each is: 10 common, 5 uncommon, 2 rare, 1 very rare. Only
    /// enchantments with levels are here (no Silk Touch, Mending, Infinity…), since every one is rolled above its
    /// vanilla maximum. Depth Strider is left out, as nothing above III does more. An item draws only from those
    /// that fit it, so the armor ones never come to the Smith's tools and weapons.
    public static final Map<Enchantment, Integer> WEIGHTS = new LinkedHashMap<>();
    static {
        for (Enchantment e : List.of(Enchantment.EFFICIENCY, Enchantment.SHARPNESS, Enchantment.POWER,
                Enchantment.QUICK_CHARGE, Enchantment.IMPALING, Enchantment.DENSITY, Enchantment.LUNGE,
                Enchantment.LURE, Enchantment.PROTECTION)) WEIGHTS.put(e, 10);
        for (Enchantment e : List.of(Enchantment.UNBREAKING, Enchantment.SMITE, Enchantment.BANE_OF_ARTHROPODS,
                Enchantment.KNOCKBACK, Enchantment.PUNCH, Enchantment.PIERCING, Enchantment.LOYALTY,
                Enchantment.BREACH, Enchantment.LUCK_OF_THE_SEA, Enchantment.FIRE_PROTECTION,
                Enchantment.FEATHER_FALLING, Enchantment.PROJECTILE_PROTECTION)) WEIGHTS.put(e, 5);
        for (Enchantment e : List.of(Enchantment.FIRE_ASPECT, Enchantment.SWEEPING_EDGE, Enchantment.RIPTIDE,
                Enchantment.WIND_BURST, Enchantment.BLAST_PROTECTION, Enchantment.RESPIRATION,
                Enchantment.FROST_WALKER)) WEIGHTS.put(e, 2);
        for (Enchantment e : List.of(Enchantment.FORTUNE, Enchantment.LOOTING, Enchantment.THORNS,
                Enchantment.SOUL_SPEED, Enchantment.SWIFT_SNEAK)) WEIGHTS.put(e, 1);
    }

    /// Moonlit levels run from one above the vanilla maximum up to this many above it.
    public static final int LEVELS_ABOVE_MAX = 5;
    /// Lower tops where higher levels break the item or do nothing: Quick Charge above V can't load a crossbow,
    /// Lure that high stops fish biting, and sneaking is at full speed by Swift Sneak V.
    private static final Map<Enchantment, Integer> LEVEL_CAPS = Map.of(
            Enchantment.QUICK_CHARGE, 5, Enchantment.LURE, 5, Enchantment.SWIFT_SNEAK, 5);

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
        int max = Math.min(enchantment.getMaxLevel() + LEVELS_ABOVE_MAX,
                LEVEL_CAPS.getOrDefault(enchantment, Integer.MAX_VALUE));
        return min + pickWeighted(random, descendingWeights(max - min + 1));
    }

    /// One enchantment from the whole table, as likely as its weight.
    public static Enchantment drawAny(Random random) {
        List<Enchantment> options = List.copyOf(WEIGHTS.keySet());
        return options.get(pickWeighted(random, WEIGHTS.values().stream().mapToInt(Integer::intValue).toArray()));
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
