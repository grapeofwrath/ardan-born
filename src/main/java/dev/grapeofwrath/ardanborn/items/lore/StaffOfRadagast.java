package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.items.Effects;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;

import java.util.List;

/// The staff of Radagast the Brown, friend of beasts and birds. Right-click an animal: it is healed, and
/// follows you for a while; a wild wolf or cat becomes yours.
public final class StaffOfRadagast extends LoreItem {
    private static final long COOLDOWN_MS = 30_000;
    private static final int FOLLOW_SECONDS = 30;
    private static final double FOLLOW_SPEED = 1.2;
    private final Cooldown cooldown = new Cooldown();

    public StaffOfRadagast() {
        super("staff_of_radagast", "Staff of Radagast", TextColor.color(0xA67C52), ItemRarity.RARE,
                Material.PRISMARINE_CRYSTALS, Material.STICK, 1);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Radagast the Brown, friend of", "all beasts and birds.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Right-click a beast: it is healed", "and follows you; a wild wolf", "or cat becomes yours");
    }

    @Override
    protected void finish(ItemStack item) {
        item.setData(io.papermc.paper.datacomponent.DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    @Override
    protected void setUp(Plugin plugin) {
        NamespacedKey key = key("recipe");
        ShapedRecipe recipe = new ShapedRecipe(key, create());
        recipe.shape("LFL", "MEM", "LSL");
        recipe.setIngredient('L', new RecipeChoice.MaterialChoice(Tag.LEAVES));
        recipe.setIngredient('F', Material.FEATHER);
        recipe.setIngredient('M', Material.MOSS_BLOCK);
        recipe.setIngredient('E', Material.EMERALD);
        recipe.setIngredient('S', Material.STICK);
        addRecipe(recipe, key);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !(event.getRightClicked() instanceof Animals beast)) return;
        Player player = event.getPlayer();
        if (!holds(player)) return;
        event.setCancelled(true);
        if (!cooldown.tryUse(player, COOLDOWN_MS)) return;
        Effects.heal(beast, Effects.maxHealth(beast));
        if ((beast instanceof Wolf || beast instanceof Cat) && beast instanceof Tameable pet && !pet.isTamed()) {
            pet.setOwner(player);
            pet.setTamed(true);
        }
        beast.getWorld().spawnParticle(Particle.HEART, beast.getLocation().add(0, beast.getHeight(), 0), 5, 0.3, 0.2, 0.3, 0);
        beast.getWorld().playSound(beast.getLocation(), Sound.ENTITY_PARROT_AMBIENT, 1f, 0.9f);
        for (int second = 1; second <= FOLLOW_SECONDS; second++) {
            beast.getScheduler().runDelayed(Effects.plugin(), _ -> {
                if (!player.isOnline() || player.getWorld() != beast.getWorld()) return;
                if (beast.getLocation().distanceSquared(player.getLocation()) > 9) {
                    beast.getPathfinder().moveTo(player, FOLLOW_SPEED);
                }
            }, null, second * 20L);
        }
    }
}
