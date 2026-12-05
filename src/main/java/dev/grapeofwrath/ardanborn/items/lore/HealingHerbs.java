package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.heritage.powers.healer.HandsOfTheHealer;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/// Herbs gathered for healing. Anyone may right-click to heal themselves a heart; in a Healer's hands they
/// are what [HandsOfTheHealer] works with.
public final class HealingHerbs extends LoreItem {
    public static final String ID = "healing_herbs";
    private static final double SELF_HEAL = 2.0; // 1 heart
    /// Only so that one click isn't counted twice.
    private static final long COOLDOWN_MS = 1_000;
    private final Cooldown cooldown = new Cooldown();

    public HealingHerbs() {
        super(ID, "Healing Herbs", TextColor.color(0xB5D98A), ItemRarity.COMMON, Material.PRISMARINE_CRYSTALS,
                Material.PINK_PETALS, 64);
    }

    public static boolean isHerbs(@Nullable ItemStack item) {
        return ID.equals(CustomItems.idOf(item)) && ItemPower.enabled(ID);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Gathered with care, and kept against need.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Right-click: you are healed 1 heart", "Healers: right-click a player to heal them",
                "Healers: sneak + right-click to heal all near");
    }

    @Override
    protected void setUp(Plugin plugin) {
        NamespacedKey key = key("recipe");
        ShapedRecipe recipe = new ShapedRecipe(key, create(4));
        recipe.shape(" F ", "FXF", " B ");
        recipe.setIngredient('F', new RecipeChoice.MaterialChoice(Tag.SMALL_FLOWERS));
        recipe.setIngredient('X', Material.FERN);
        recipe.setIngredient('B', Material.BONE_MEAL);
        addRecipe(recipe, key);
    }

    /// A Healer's sneaking click and their click on another player belong to [HandsOfTheHealer].
    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (!Powers.isRightClick(event.getAction()) || !is(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !enabled()) return;
        if (PlayerHeritage.has(player, HandsOfTheHealer.ID)
                && (player.isSneaking() || HandsOfTheHealer.justTouched(player))) return;
        if (player.getHealth() >= Effects.maxHealth(player)) return;
        if (!cooldown.tryUseQuiet(player, COOLDOWN_MS)) return;
        Effects.heal(player, SELF_HEAL);
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1.2, 0), 8, 0.4, 0.5, 0.4, 0);
        player.playSound(player.getLocation(), Sound.BLOCK_AZALEA_LEAVES_BREAK, 1f, 1.2f);
        if (player.getGameMode() != GameMode.CREATIVE) player.getInventory().getItemInMainHand().subtract();
    }
}
