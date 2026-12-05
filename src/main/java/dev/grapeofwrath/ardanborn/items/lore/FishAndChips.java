package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.Keys;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.FoodProperties;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.Plugin;

import java.util.List;

/// A dish of Lake-town that only a Fisherman can make (Lake-town Kitchens): it only fills better than plain
/// cooked fish.
public final class FishAndChips extends LoreItem {
    public static final String ID = "fish_and_chips";
    /// The recipe, which Lake-town Kitchens keeps to Fishermen.
    public static final NamespacedKey RECIPE = Keys.key(ID + "_recipe");

    public FishAndChips() {
        super(ID, "Fish and Chips", TextColor.color(0xE0B060), ItemRarity.COMMON, Material.PRISMARINE_CRYSTALS,
                Material.COOKED_COD, 64);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Such as Sam longed for in Ithilien.");
    }

    @Override
    protected List<String> uses() {
        return List.of();
    }

    @Override
    protected void finish(ItemStack item) {
        item.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(8).saturation(10f).build());
        item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable().animation(ItemUseAnimation.EAT).build());
    }

    @Override
    protected void setUp(Plugin plugin) {
        ShapelessRecipe recipe = new ShapelessRecipe(RECIPE, create(3));
        recipe.addIngredient(2, Material.COOKED_COD).addIngredient(2, Material.BAKED_POTATO);
        addRecipe(recipe, RECIPE);
    }
}
