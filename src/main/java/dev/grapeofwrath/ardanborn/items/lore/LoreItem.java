package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.armor.ArmorSets;
import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import dev.grapeofwrath.ardanborn.weapons.ToolUpgrade;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.ItemLore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/// An item out of the old tales that belongs to no one people. Each is built the same way: on an item that
/// does nothing of its own (unless the item must be a real arrow, helmet or shield), wearing another item's
/// look, tagged with its id. The id is stored on items, so it never changes once released.
public abstract class LoreItem implements Listener {
    protected final String id;
    private final String name;
    private final TextColor color;
    private final ItemRarity rarity;
    private final Material base;
    private final @Nullable Material look;
    private final int stack;

    /// `look` null keeps the base item's own look.
    protected LoreItem(String id, String name, TextColor color, ItemRarity rarity, Material base,
                       @Nullable Material look, int stack) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.rarity = rarity;
        this.base = base;
        this.look = look;
        this.stack = stack;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    /// The grey italic lines at the top of the tooltip.
    protected abstract List<String> flavor();

    /// The blue lines saying what it does.
    protected abstract List<String> uses();

    /// Sets anything else the item needs (food, a cooldown, armor). Called once per item made.
    protected void finish(ItemStack item) {}

    /// Recipes, loot and anything else to set up once.
    protected void setUp(Plugin plugin) {}

    public ItemStack create() {
        ItemStack item = ItemStack.of(base);
        if (look != null) item.setData(DataComponentTypes.ITEM_MODEL, look.getKey());
        item.setData(DataComponentTypes.ITEM_NAME, Component.text(name, color));
        item.setData(DataComponentTypes.RARITY, rarity);
        if (stack != base.getMaxStackSize()) item.setData(DataComponentTypes.MAX_STACK_SIZE, stack);
        item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, CustomModelData.customModelData().addString(id).build());
        ItemLore.Builder lore = ItemLore.lore();
        for (String line : flavor()) {
            lore.addLine(Component.text(line, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, true));
        }
        if (!flavor().isEmpty() && !uses().isEmpty()) lore.addLine(Component.empty());
        for (String line : uses()) lore.addLine(ToolUpgrade.lore(line, NamedTextColor.BLUE));
        item.setData(DataComponentTypes.LORE, lore.build());
        finish(item);
        CustomItems.tag(item, id);
        return item;
    }

    public ItemStack create(int amount) {
        ItemStack item = create();
        item.setAmount(amount);
        return item;
    }

    public boolean is(@Nullable ItemStack item) {
        return id.equals(CustomItems.idOf(item));
    }

    /// It does its work: it isn't switched off in the config.
    protected boolean enabled() {
        return ItemPower.enabled(id);
    }

    protected boolean holds(Player player) {
        return is(player.getInventory().getItemInMainHand()) && enabled();
    }

    protected NamespacedKey key(String suffix) {
        return Keys.key(id + (suffix.isEmpty() ? "" : "_" + suffix));
    }

    /// Adds a recipe so that it is removed with the others on disable, and shown in the recipe book.
    protected static void addRecipe(Recipe recipe, NamespacedKey key) {
        Bukkit.addRecipe(recipe);
        ArmorSets.trackRecipe(key);
    }
}
