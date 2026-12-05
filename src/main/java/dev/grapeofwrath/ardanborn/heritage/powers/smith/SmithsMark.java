package dev.grapeofwrath.ardanborn.heritage.powers.smith;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.MoonSense;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Notices;
import net.kyori.adventure.text.Component;
import dev.grapeofwrath.ardanborn.items.Effects;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/** Smith: work made to last, and blessed under the full moon. */
public final class SmithsMark extends BasePower {
    public static final String ID = "smiths_mark";
    /// Items that count as tools or weapons for the full-moon enchantment.
    private static final List<Tag<Material>> TOOLS_AND_WEAPONS = List.of(
            Tag.ITEMS_ENCHANTABLE_MINING, Tag.ITEMS_ENCHANTABLE_WEAPON, Tag.ITEMS_ENCHANTABLE_MELEE_WEAPON,
            Tag.ITEMS_ENCHANTABLE_SHARP_WEAPON, Tag.ITEMS_ENCHANTABLE_BOW, Tag.ITEMS_ENCHANTABLE_CROSSBOW,
            Tag.ITEMS_ENCHANTABLE_MACE, Tag.ITEMS_ENCHANTABLE_TRIDENT, Tag.ITEMS_ENCHANTABLE_LUNGE,
            Tag.ITEMS_ENCHANTABLE_FISHING);

    /// The full-moon enchantments and how likely each is: 10 common, 5 uncommon, 2 rare, 1 very rare.
    /// Only enchantments with levels are here (no Silk Touch, Mending, Infinity…), since every one is
    /// rolled above its vanilla maximum. Only those that fit the crafted item are drawn from.
    private static final Map<Enchantment, Integer> WEIGHTS = new LinkedHashMap<>();
    static {
        for (Enchantment e : List.of(Enchantment.EFFICIENCY, Enchantment.SHARPNESS, Enchantment.POWER,
                Enchantment.QUICK_CHARGE, Enchantment.IMPALING, Enchantment.DENSITY, Enchantment.LUNGE,
                Enchantment.LURE)) WEIGHTS.put(e, 10);
        for (Enchantment e : List.of(Enchantment.UNBREAKING, Enchantment.SMITE, Enchantment.BANE_OF_ARTHROPODS,
                Enchantment.KNOCKBACK, Enchantment.PUNCH, Enchantment.PIERCING, Enchantment.LOYALTY,
                Enchantment.BREACH, Enchantment.LUCK_OF_THE_SEA)) WEIGHTS.put(e, 5);
        for (Enchantment e : List.of(Enchantment.FIRE_ASPECT, Enchantment.SWEEPING_EDGE, Enchantment.RIPTIDE,
                Enchantment.WIND_BURST)) WEIGHTS.put(e, 2);
        for (Enchantment e : List.of(Enchantment.FORTUNE, Enchantment.LOOTING)) WEIGHTS.put(e, 1);
    }

    /// How many enchantments a moonlit item gets, by weight: usually one, rarely two, very rarely three.
    private static final int[] COUNT_WEIGHTS = {0, 89, 10, 1};

    /// Moonlit levels run from one above the vanilla maximum up to this many above it.
    private static final int LEVELS_ABOVE_MAX = 5;
    /// Lower tops where higher levels break the item: Quick Charge above V can't load a crossbow, and
    /// Lure that high stops fish biting.
    private static final Map<Enchantment, Integer> LEVEL_CAPS = Map.of(
            Enchantment.QUICK_CHARGE, 5, Enchantment.LURE, 5);

    /// Moonlit items a player may forge each full moon.
    private static final int PER_FULL_MOON = 2;
    /// Kept on the player, so relogging or a restart doesn't reset the count: the day of the full moon
    /// they last forged under, and how many moonlit items they've made that night. The count also seeds
    /// the roll, so the preview is the same however often the grid changes.
    private static final NamespacedKey MOON_DAY = Keys.key("moonlit_day");
    private static final NamespacedKey MOON_COUNT = Keys.key("moonlit_count");
    /// On the result-slot preview only: the item as rolled, given in its place when it's taken.
    private static final NamespacedKey UNVEILED = Keys.key("moonlit_unveiled");
    private static final String VEIL_LORE = "Moonlight lies upon it, unread.";
    /// Ticks between the strikes when an item gets more than one moonlit enchantment.
    private static final long STRIKE_GAP_TICKS = 8;

    public SmithsMark() {
        super(ID, "Smith's Mark",
                "You alone may inscribe the Cirth upon weapons, tools and boots. And twice in each full moon, a tool or weapon that you forge beneath its open sky gains an enchantment beyond its usual maximum, by up to 5 levels. At each nightfall you know the moon, and how many nights remain until it is full.");
    }

    @Override
    public void tick(Player p) {
        MoonSense.tellAtNightfall(p);
    }

    /** Moonlit items this player may still forge tonight. */
    public static int moonlitLeftTonight(Player p) {
        return Math.max(0, PER_FULL_MOON - forgedTonight(p));
    }

    /** Whether a player has Smith's Mark (the Smith class). */
    public static boolean isSmith(Player player) {
        return PlayerHeritage.has(player, ID);
    }

    private static long today(Player p) {
        return p.getWorld().getFullTime() / 24000L;
    }

    /// Moonlit items this player has forged tonight.
    private static int forgedTonight(Player p) {
        var pdc = p.getPersistentDataContainer();
        Long day = pdc.get(MOON_DAY, PersistentDataType.LONG);
        if (day == null || day != today(p)) return 0;
        return pdc.getOrDefault(MOON_COUNT, PersistentDataType.INTEGER, 0);
    }

    /// Whether an item carries a moonlit enchantment: any level above the vanilla maximum.
    private static boolean isMoonlit(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return false;
        for (Map.Entry<Enchantment, Integer> entry : item.getEnchantments().entrySet()) {
            if (entry.getValue() > entry.getKey().getMaxLevel()) return true;
        }
        return false;
    }

    /// Runs after RecipeGuardListener, which may have cleared the result. Changing the result slot
    /// also covers shift-click crafting, and shows in the preview.
    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PrepareItemCraftEvent.class, EventPriority.HIGH, false,
                e -> e.getView().getPlayer() instanceof Player p ? p : null, (p, e) -> {
                    ItemStack result = e.getInventory().getResult();
                    if (result == null || result.isEmpty()) return;
                    if (!underFullMoon(p) || !isToolOrWeapon(result) || forgedTonight(p) >= PER_FULL_MOON) return;
                    ItemStack marked = result.clone();
                    if (addMoonlitEnchantment(p, marked)) e.getInventory().setResult(veil(marked));
                });
        // Whoever takes a moonlit item, so the limit holds even after the Smith has changed their heritage.
        hooks.always(CraftItemEvent.class, EventPriority.HIGH, true, SmithsMark::onCraft);
    }

    /// A moonlit item must be taken one at a time: a shift-click could forge several at once and pass
    /// the nightly limit. Taking one counts towards it, and the next rolls afresh.
    private static void onCraft(CraftItemEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (!isMoonlit(e.getCurrentItem())) return;
        if (e.isShiftClick()) {
            e.setCancelled(true);
            Notices.actionBar(player, Component.text("The work of moonlight is taken singly.", NamedTextColor.GRAY));
            return;
        }
        ItemStack revealed = unveil(e.getCurrentItem());
        if (revealed != null) e.setCurrentItem(revealed); // taken by the click that follows the event
        else revealed = e.getCurrentItem();
        int forged = forgedTonight(player) + 1;
        var pdc = player.getPersistentDataContainer();
        pdc.set(MOON_DAY, PersistentDataType.LONG, today(player));
        pdc.set(MOON_COUNT, PersistentDataType.INTEGER, forged);
        int left = PER_FULL_MOON - forged;
        Notices.actionBar(player, Component.text(left > 0
                ? "The moon is upon your work. " + left + " more tonight."
                : "The moon has no more to give this night.", NamedTextColor.AQUA));
        strikeWorkplace(e, player, moonlitCount(revealed));
    }

    /// The preview hides its enchantments (the glint still shows) and says so; the item as rolled is
    /// kept inside it, and handed over whole when it's taken.
    private static ItemStack veil(ItemStack marked) {
        ItemStack veiled = marked.clone();
        TooltipDisplay old = veiled.getData(DataComponentTypes.TOOLTIP_DISPLAY);
        TooltipDisplay.Builder display = TooltipDisplay.tooltipDisplay();
        if (old != null) display.hideTooltip(old.hideTooltip()).hiddenComponents(old.hiddenComponents());
        veiled.setData(DataComponentTypes.TOOLTIP_DISPLAY, display.addHiddenComponents(DataComponentTypes.ENCHANTMENTS).build());
        List<Component> lore = new ArrayList<>(Objects.requireNonNullElse(veiled.lore(), List.of()));
        lore.add(Component.text(VEIL_LORE, NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, true));
        veiled.lore(lore);
        veiled.editPersistentDataContainer(pdc -> pdc.set(UNVEILED, PersistentDataType.BYTE_ARRAY, marked.serializeAsBytes()));
        return veiled;
    }

    /// The item as rolled, or null if this one isn't veiled.
    private static @Nullable ItemStack unveil(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return null;
        byte[] bytes = item.getPersistentDataContainer().get(UNVEILED, PersistentDataType.BYTE_ARRAY);
        return bytes == null ? null : ItemStack.deserializeBytes(bytes);
    }

    /// How many of an item's enchantments are above their vanilla maximum.
    private static int moonlitCount(ItemStack item) {
        int count = 0;
        for (Map.Entry<Enchantment, Integer> entry : item.getEnchantments().entrySet()) {
            if (entry.getValue() > entry.getKey().getMaxLevel()) count++;
        }
        return count;
    }

    /// Lightning falls on the crafting table (or on the Smith, crafting from their own grid), once for
    /// each moonlit enchantment. Only the effect: it burns nothing and harms no one.
    private static void strikeWorkplace(CraftItemEvent e, Player player, int strikes) {
        Location table = e.getInventory().getType() == InventoryType.WORKBENCH ? e.getInventory().getLocation() : null;
        Location at = table != null ? table.toCenterLocation() : player.getLocation();
        for (int i = 0; i < strikes; i++) {
            if (i == 0) at.getWorld().strikeLightningEffect(at);
            else Bukkit.getScheduler().runTaskLater(Effects.plugin(), () -> at.getWorld().strikeLightningEffect(at), i * STRIKE_GAP_TICKS);
        }
    }

    private static boolean isToolOrWeapon(ItemStack item) {
        for (Tag<Material> tag : TOOLS_AND_WEAPONS) {
            if (tag.isTagged(item.getType())) return true;
        }
        return false;
    }

    /// Night of a full moon in the Overworld, with nothing between you and the sky.
    private static boolean underFullMoon(Player p) {
        World world = p.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) return false;
        long time = world.getTime();
        if (time < 13000 || time > 23000) return false;
        if (Powers.moonPhase(world) != 0) return false; // phase 0 = full moon
        return p.getLocation().getBlock().getLightFromSky() == 15;
    }

    private static boolean addMoonlitEnchantment(Player p, ItemStack item) {
        Random random = new Random(Objects.hash(p.getUniqueId(), today(p), item.getType(), forgedTonight(p)));

        int wanted = pickWeighted(random, COUNT_WEIGHTS);
        boolean added = false;
        for (int i = 0; i < wanted; i++) {
            Enchantment chosen = drawEnchantment(random, item);
            if (chosen == null) break; // nothing else fits
            int min = chosen.getMaxLevel() + 1;
            int max = Math.min(chosen.getMaxLevel() + LEVELS_ABOVE_MAX, LEVEL_CAPS.getOrDefault(chosen, Integer.MAX_VALUE));
            // Unsafe: these levels are beyond what the game allows normally.
            item.addUnsafeEnchantment(chosen, min + pickWeighted(random, descendingWeights(max - min + 1)));
            added = true;
        }
        return added;
    }

    /// One enchantment from the table that fits the item, doesn't clash with what it has, and isn't
    /// already at a moonlit level (so an enchantment the recipe already gave can still be raised).
    private static @Nullable Enchantment drawEnchantment(Random random, ItemStack item) {
        List<Enchantment> options = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        for (Map.Entry<Enchantment, Integer> entry : WEIGHTS.entrySet()) {
            Enchantment ench = entry.getKey();
            if (!ench.canEnchantItem(item) || item.getEnchantmentLevel(ench) > ench.getMaxLevel()) continue;
            boolean conflicts = item.getEnchantments().keySet().stream()
                    .anyMatch(other -> other != ench && ench.conflictsWith(other));
            if (conflicts) continue;
            options.add(ench);
            weights.add(entry.getValue());
        }
        if (options.isEmpty()) return null;
        return options.get(pickWeighted(random, weights.stream().mapToInt(Integer::intValue).toArray()));
    }

    /// The index of one entry, each as likely as its weight.
    private static int pickWeighted(Random random, int[] weights) {
        int total = 0;
        for (int w : weights) total += w;
        int roll = random.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) return i;
        }
        return weights.length - 1;
    }

    /// Weights n, n-1 … 1, so the lowest level is likeliest. E.g. Fortune IV–VIII: IV is 5 times as
    /// likely as VIII.
    private static int[] descendingWeights(int n) {
        int[] weights = new int[n];
        for (int i = 0; i < n; i++) weights[i] = n - i;
        return weights;
    }
}
