package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.Keys;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PotionContents;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/// Miruvor, the cordial of Imladris, which only an Apothecary can make (Cordial of Imladris): a honey bottle,
/// Healing Herbs and a potion of Regeneration. Drinking it fills your hunger, gives Regeneration II, and lifts
/// weariness.
/// Draughts made from the Evenstar in earlier versions carry the same id and work the same.
public final class Miruvor extends LoreItem {
    public static final String ID = "miruvor";
    /// The recipe, which Cordial of Imladris keeps to Apothecaries.
    public static final NamespacedKey RECIPE = Keys.key(ID + "_recipe");
    private static final TextColor COLOR = TextColor.color(0xC9D8FF);
    private static final int REGEN_TICKS = 160;
    private static final List<PotionEffectType> CLEARS = List.of(
            PotionEffectType.SLOWNESS, PotionEffectType.WEAKNESS, PotionEffectType.MINING_FATIGUE);
    private static final Set<PotionType> REGENERATION = EnumSet.of(
            PotionType.REGENERATION, PotionType.LONG_REGENERATION, PotionType.STRONG_REGENERATION);

    /// Other features that miruvor eases (the ring's Shadow, the Morgul wound) register here.
    private static final List<Consumer<Player>> ON_DRINK = new ArrayList<>();

    public Miruvor() {
        super(ID, "Miruvor", COLOR, ItemRarity.RARE, Material.HONEY_BOTTLE, null, 16);
    }

    public static void onDrink(Consumer<Player> effect) {
        ON_DRINK.add(effect);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Of its making the Elves do not speak.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Hunger is filled, hurts are healed,", "and weariness is lifted");
    }

    @Override
    protected void finish(ItemStack item) {
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    @Override
    protected void setUp(Plugin plugin) {
        ShapelessRecipe recipe = new ShapelessRecipe(RECIPE, create());
        recipe.addIngredient(Material.HONEY_BOTTLE);
        recipe.addIngredient(RecipeChoice.predicateChoice(HealingHerbs::isHerbs, LoreItems.create(HealingHerbs.ID)));
        recipe.addIngredient(RecipeChoice.predicateChoice(Miruvor::isRegeneration, regeneration()));
        addRecipe(recipe, RECIPE);
    }

    private static boolean isRegeneration(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.POTION) return false;
        PotionContents contents = item.getData(DataComponentTypes.POTION_CONTENTS);
        return contents != null && contents.potion() != null && REGENERATION.contains(contents.potion());
    }

    private static ItemStack regeneration() {
        ItemStack potion = ItemStack.of(Material.POTION);
        potion.setData(DataComponentTypes.POTION_CONTENTS,
                PotionContents.potionContents().potion(PotionType.REGENERATION).build());
        return potion;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrinkEvent(PlayerItemConsumeEvent event) {
        if (!enabled() || !is(event.getItem())) return;
        Player player = event.getPlayer();
        player.setFoodLevel(20);
        player.setSaturation(Math.max(player.getSaturation(), 10f));
        CLEARS.forEach(player::removePotionEffect);
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, REGEN_TICKS, 1, false, true, true));
        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1.2, 0), 15, 0.3, 0.4, 0.3, 0.02);
        ON_DRINK.forEach(effect -> effect.accept(player));
    }
}
