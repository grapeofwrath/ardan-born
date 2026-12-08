package dev.grapeofwrath.ardanborn.heritage;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.armor.ArmorSets;
import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.items.Notices;
import dev.grapeofwrath.ardanborn.weapons.RaceTemplate;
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
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

/// The Mirror of Galadriel: used, it lets a player choose their whole heritage anew. It is used up only when
/// they confirm; if they keep their heritage instead, they keep the Mirror.
public final class MirrorOfGaladriel implements Listener {
    public static final String ID = "mirror_of_galadriel";
    private static final NamespacedKey RECIPE = Keys.key(ID);
    private static final TextColor COLOR = TextColor.color(0xCFE3F0);

    public static void register(Plugin plugin) {
        plugin.getServer().getPluginManager().registerEvents(new MirrorOfGaladriel(), plugin);
        updateRecipe();
    }

    /// Adds or removes the recipe as `heritage.mirror-recipe` says, on start and on reload.
    public static void updateRecipe() {
        Bukkit.removeRecipe(RECIPE);
        if (!PlayerHeritage.mirrorRecipe()) return;
        // Leaves and Light are matched by their item id, so older copies with other lore still count.
        ShapedRecipe recipe = new ShapedRecipe(RECIPE, create());
        recipe.shape("DLD", "LWL", "DTD");
        recipe.setIngredient('D', Material.DIAMOND);
        recipe.setIngredient('L', RecipeChoice.predicateChoice(RaceTemplate.MALLORN_LEAF::is, RaceTemplate.MALLORN_LEAF.create()));
        recipe.setIngredient('T', RecipeChoice.predicateChoice(RaceTemplate.LIGHT_OF_THE_TREES::is,
                RaceTemplate.LIGHT_OF_THE_TREES.create()));
        recipe.setIngredient('W', RecipeChoice.predicateChoice(MirrorOfGaladriel::isWaterBottle, waterBottle()));
        Bukkit.addRecipe(recipe);
        ArmorSets.trackRecipe(RECIPE);
    }

    public static ItemStack create() {
        // Built on prismarine crystals, so it can't be drunk, placed or used in vanilla recipes.
        ItemStack item = ItemStack.of(Material.PRISMARINE_CRYSTALS);
        item.setData(DataComponentTypes.ITEM_MODEL, Material.POTION.getKey());
        item.setData(DataComponentTypes.ITEM_NAME, Component.text("Mirror of Galadriel", COLOR));
        item.setData(DataComponentTypes.RARITY, ItemRarity.EPIC);
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, CustomModelData.customModelData().addString(ID).build());
        item.setData(DataComponentTypes.LORE, ItemLore.lore()
                .addLine(Component.text("It shows what has been, and what yet may be.", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, true))
                .addLine(Component.empty())
                .addLine(ToolUpgrade.lore("Right-click: choose your heritage anew", NamedTextColor.BLUE))
                .build());
        CustomItems.tag(item, ID);
        return item;
    }

    public static boolean is(@Nullable ItemStack item) {
        return ID.equals(CustomItems.idOf(item));
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR
                && event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        if (!is(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (HeritageScreen.choosing(player) || event.getHand() == null) return;
        EquipmentSlot hand = event.getHand();
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BEACON_AMBIENT, 0.8f, 1.6f);
        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 30, 0.4, 0.6, 0.4, 0.02);
        HeritageScreen.openAll(player, p -> consume(p, hand), true);
    }

    /// Takes one Mirror from the hand it was used from, or else from anywhere in the inventory. If there is none,
    /// the choice is refused.
    private static boolean consume(Player player, EquipmentSlot hand) {
        PlayerInventory inventory = player.getInventory();
        ItemStack held = inventory.getItem(hand);
        if (is(held)) {
            held.subtract();
            inventory.setItem(hand, held);
            return true;
        }
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (is(item)) {
                item.subtract();
                inventory.setItem(slot, item);
                return true;
            }
        }
        Notices.actionBar(player, Component.text("The Mirror is gone from you, and the vision with it.", NamedTextColor.GRAY));
        return false;
    }

    private static ItemStack waterBottle() {
        ItemStack bottle = ItemStack.of(Material.POTION);
        bottle.setData(DataComponentTypes.POTION_CONTENTS,
                io.papermc.paper.datacomponent.item.PotionContents.potionContents()
                        .potion(org.bukkit.potion.PotionType.WATER).build());
        return bottle;
    }

    private static boolean isWaterBottle(ItemStack item) {
        if (item.getType() != Material.POTION) return false;
        var contents = item.getData(DataComponentTypes.POTION_CONTENTS);
        return contents != null && contents.potion() == org.bukkit.potion.PotionType.WATER
                && contents.customEffects().isEmpty();
    }
}
