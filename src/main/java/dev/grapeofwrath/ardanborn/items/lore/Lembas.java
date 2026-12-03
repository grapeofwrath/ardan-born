package dev.grapeofwrath.ardanborn.items.lore;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.FoodProperties;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/// The waybread of the Elves. One bite fills you wholly, and for a while after you do not hunger.
public final class Lembas extends LoreItem {
    private static final long SUSTAINED_MS = 120_000;
    private static final double CHEST_CHANCE = 0.10;
    private final NamespacedKey until = key("until");

    public Lembas() {
        super("lembas", "Lembas", TextColor.color(0xEADBB0), ItemRarity.UNCOMMON, Material.PRISMARINE_CRYSTALS,
                Material.BREAD, 16);
    }

    @Override
    protected List<String> flavor() {
        return List.of("One will keep a traveller on his feet", "for a day of long labour.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Fills you wholly, and for a", "while you do not hunger");
    }

    @Override
    protected void finish(ItemStack item) {
        item.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(20).saturation(20f).canAlwaysEat(true).build());
        item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable().consumeSeconds(1.6f)
                .animation(ItemUseAnimation.EAT).build());
    }

    @Override
    protected void setUp(Plugin plugin) {
        NamespacedKey key = key("recipe");
        ShapedRecipe recipe = new ShapedRecipe(key, create(4));
        recipe.shape("LWL", "WGW", "LHL");
        recipe.setIngredient('L', new RecipeChoice.MaterialChoice(Tag.LEAVES));
        recipe.setIngredient('W', Material.WHEAT);
        recipe.setIngredient('G', Material.GOLDEN_APPLE);
        recipe.setIngredient('H', Material.HONEY_BOTTLE);
        addRecipe(recipe, key);
        for (String place : List.of("chests/stronghold", "chests/woodland_mansion", "chests/pillager_outpost")) {
            LoreLoot.chest(LoreLoot.tables(place), () -> create(ThreadLocalRandom.current().nextInt(1, 4)), CHEST_CHANCE);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent event) {
        if (!is(event.getItem()) || !enabled()) return;
        event.getPlayer().getPersistentDataContainer()
                .set(until, PersistentDataType.LONG, System.currentTimeMillis() + SUSTAINED_MS);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHunger(EntityExhaustionEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Long end = player.getPersistentDataContainer().get(until, PersistentDataType.LONG);
        if (end == null) return;
        if (end > System.currentTimeMillis()) {
            event.setCancelled(true);
        } else {
            player.getPersistentDataContainer().remove(until);
        }
    }
}
