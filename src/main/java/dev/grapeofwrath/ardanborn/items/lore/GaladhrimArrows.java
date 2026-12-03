package dev.grapeofwrath.ardanborn.items.lore;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;

import java.util.List;

/// Arrows of the Elves of Lórien: real arrows, which fly faster (and so farther) and strike harder. The
/// arrow remembers what it was, so picking it up gives back an arrow of the Galadhrim.
public final class GaladhrimArrows extends LoreItem {
    private static final double SPEED = 1.25;
    private static final double EXTRA_DAMAGE = 1;

    public GaladhrimArrows() {
        super("arrows_of_the_galadhrim", "Arrow of the Galadhrim", TextColor.color(0xCFE6C0), ItemRarity.COMMON,
                Material.ARROW, Material.SPECTRAL_ARROW, 64);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Grey-feathered, from the trees of Lórien.");
    }

    @Override
    protected List<String> uses() {
        return List.of("It flies farther and strikes harder");
    }

    @Override
    protected void setUp(Plugin plugin) {
        NamespacedKey key = key("recipe");
        ShapedRecipe recipe = new ShapedRecipe(key, create(8));
        recipe.shape(" A ", "SSS", "FFF");
        recipe.setIngredient('A', Material.AMETHYST_SHARD);
        recipe.setIngredient('S', Material.STICK);
        recipe.setIngredient('F', Material.FEATHER);
        addRecipe(recipe, key);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!is(event.getConsumable()) || !enabled() || !(event.getProjectile() instanceof AbstractArrow arrow)) return;
        arrow.setVelocity(arrow.getVelocity().multiply(SPEED));
        arrow.setDamage(arrow.getDamage() + EXTRA_DAMAGE);
    }
}
