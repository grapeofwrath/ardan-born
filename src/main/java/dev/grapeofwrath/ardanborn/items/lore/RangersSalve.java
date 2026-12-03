package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.afflictions.MorgulWound;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.items.Effects;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.Plugin;

import java.util.List;

/// The Rangers' salve: right-click to heal 4 hearts over 4 seconds. A Morgul wound it cannot cure, but it
/// holds the cold back for a while, as the Staff of Rest does.
public final class RangersSalve extends LoreItem {
    private static final double HEAL_EACH_SECOND = 2;
    private static final int SECONDS = 4;
    private static final long COOLDOWN_MS = 10_000;
    private final Cooldown cooldown = new Cooldown();

    public RangersSalve() {
        super("rangers_salve", "Ranger's Salve", TextColor.color(0x9CC46A), ItemRarity.COMMON,
                Material.PRISMARINE_CRYSTALS, Material.SLIME_BALL, 16);
    }

    @Override
    protected List<String> flavor() {
        return List.of("A craft of the Rangers of the North.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Right-click: your hurts are eased,", "and a Morgul wound held back");
    }

    @Override
    protected void setUp(Plugin plugin) {
        NamespacedKey key = key("recipe");
        ShapelessRecipe recipe = new ShapelessRecipe(key, create(2));
        recipe.addIngredient(Material.KELP);
        recipe.addIngredient(Material.HONEY_BOTTLE);
        recipe.addIngredient(new RecipeChoice.MaterialChoice(Material.SWEET_BERRIES, Material.GLOW_BERRIES));
        addRecipe(recipe, key);
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!is(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !enabled()) return;
        if (!cooldown.tryUse(player, COOLDOWN_MS)) return;
        for (int second = 0; second < SECONDS; second++) {
            player.getScheduler().runDelayed(Effects.plugin(), _ -> Effects.heal(player, HEAL_EACH_SECOND),
                    null, 1L + second * 20L);
        }
        MorgulWound.holdBack(player);
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1.2, 0), 10, 0.4, 0.5, 0.4, 0);
        player.playSound(player.getLocation(), Sound.ITEM_HONEY_BOTTLE_DRINK, 1f, 1.2f);
        if (player.getGameMode() != GameMode.CREATIVE) player.getInventory().getItemInMainHand().subtract();
    }
}
