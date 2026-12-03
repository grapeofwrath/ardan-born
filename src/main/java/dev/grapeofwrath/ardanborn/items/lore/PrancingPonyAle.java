package dev.grapeofwrath.ardanborn.items.lore;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.PotionContents;
import io.papermc.paper.datacomponent.item.UseRemainder;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/// Butterbur's good ale. Cheap to brew in a crafting grid, sold by farmers and butchers, and kept in village
/// houses. It quickens the hand and mends the body; but the third in a row goes to the head.
public final class PrancingPonyAle extends LoreItem {
    private static final int TICKS = 600;
    private static final int NAUSEA_TICKS = 200;
    /// Drinks closer together than this count as in a row.
    private static final long ROW_MS = 60_000;
    private static final int TOO_MANY = 3;
    private static final double HOUSE_CHANCE = 0.10;
    private final NamespacedKey count = key("count");
    private final NamespacedKey last = key("last");
    private Plugin plugin;

    public PrancingPonyAle() {
        super("ale_of_the_prancing_pony", "Ale of the Prancing Pony", TextColor.color(0xD9A441), ItemRarity.COMMON,
                Material.PRISMARINE_CRYSTALS, Material.POTION, 16);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Brewed by Barliman Butterbur at Bree.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Haste and healing for a while;", "but do not drink too deep");
    }

    @Override
    protected void finish(ItemStack item) {
        // The potion's look takes its color from this.
        item.setData(DataComponentTypes.POTION_CONTENTS,
                PotionContents.potionContents().customColor(Color.fromRGB(0xC98A2B)).build());
        item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable().consumeSeconds(1.6f)
                .animation(ItemUseAnimation.DRINK).sound(Key.key("entity.generic.drink"))
                .hasConsumeParticles(false).build());
        item.setData(DataComponentTypes.USE_REMAINDER, UseRemainder.useRemainder(ItemStack.of(Material.GLASS_BOTTLE)));
    }

    @Override
    protected void setUp(Plugin plugin) {
        this.plugin = plugin;
        NamespacedKey key = key("recipe");
        ShapelessRecipe recipe = new ShapelessRecipe(key, create());
        ItemStack water = ItemStack.of(Material.POTION);
        water.setData(DataComponentTypes.POTION_CONTENTS, PotionContents.potionContents().potion(PotionType.WATER).build());
        recipe.addIngredient(RecipeChoice.exactChoice(water));
        recipe.addIngredient(Material.WHEAT);
        recipe.addIngredient(Material.SUGAR);
        addRecipe(recipe, key);
        LoreLoot.chest(path -> path.startsWith("chests/village/") && path.endsWith("_house"),
                () -> create(ThreadLocalRandom.current().nextInt(1, 3)), HOUSE_CHANCE);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrink(PlayerItemConsumeEvent event) {
        if (!is(event.getItem()) || !enabled()) return;
        Player player = event.getPlayer();
        player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, TICKS, 0));
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, TICKS, 0));
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        long now = System.currentTimeMillis();
        long previous = pdc.getOrDefault(last, PersistentDataType.LONG, 0L);
        int inRow = now - previous < ROW_MS ? pdc.getOrDefault(count, PersistentDataType.INTEGER, 0) + 1 : 1;
        pdc.set(last, PersistentDataType.LONG, now);
        pdc.set(count, PersistentDataType.INTEGER, inRow);
        if (inRow >= TOO_MANY) player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, NAUSEA_TICKS, 0));
    }

    /// When a farmer or butcher first learns their apprentice trades, they also come to sell ale.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrade(VillagerAcquireTradeEvent event) {
        if (!(event.getEntity() instanceof Villager villager) || villager.getVillagerLevel() != 2) return;
        Villager.Profession job = villager.getProfession();
        if (job != Villager.Profession.FARMER && job != Villager.Profession.BUTCHER) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!villager.isValid()) return;
            List<MerchantRecipe> recipes = new ArrayList<>(villager.getRecipes());
            for (MerchantRecipe recipe : recipes) {
                if (is(recipe.getResult())) return;
            }
            MerchantRecipe ale = new MerchantRecipe(create(), 0, 12, true, 5, 0.05f);
            ale.addIngredient(ItemStack.of(Material.EMERALD));
            recipes.add(ale);
            villager.setRecipes(recipes);
        });
    }
}
