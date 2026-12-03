package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.items.Notices;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/// The Ulumúri, the great horns of Ulmo, made of white shell. Blown in water, it gives Dolphin's Grace and
/// Conduit Power to you and the players near you.
public final class HornOfUlumuri extends LoreItem {
    private static final long COOLDOWN_MS = 300_000;
    private static final int TICKS = 1200;
    private static final double RANGE = 16;
    private final Cooldown cooldown = new Cooldown();

    public HornOfUlumuri() {
        super("horn_of_ulumuri", "Horn of Ulumúri", TextColor.color(0xE8F2F0), ItemRarity.EPIC,
                Material.PRISMARINE_CRYSTALS, Material.NAUTILUS_SHELL, 1);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Those who hear it hear it ever after,", "and longing for the Sea leaves them never.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Right-click in water: you and those", "near you swim as the sea's own");
    }

    @Override
    protected void finish(ItemStack item) {
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    @Override
    protected void setUp(Plugin plugin) {
        NamespacedKey key = key("recipe");
        ShapedRecipe recipe = new ShapedRecipe(key, create());
        recipe.shape("PNP", "PGP", "PHP");
        recipe.setIngredient('P', Material.PRISMARINE_SHARD);
        recipe.setIngredient('N', Material.NAUTILUS_SHELL);
        recipe.setIngredient('G', Material.GOAT_HORN);
        recipe.setIngredient('H', Material.HEART_OF_THE_SEA);
        addRecipe(recipe, key);
        LoreLoot.chest(LoreLoot.table("chests/underwater_ruin_big"), this::create, 0.02);
        LoreLoot.chest(LoreLoot.table("chests/shipwreck_treasure"), this::create, 0.02);
        LoreLoot.mob(EntityType.ELDER_GUARDIAN, this::create, 0.15);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBlow(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!is(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !enabled()) return;
        if (!player.isInWater()) {
            Notices.actionBar(player, Component.text("It must be blown in the water.", NamedTextColor.GRAY));
            return;
        }
        if (!cooldown.tryUse(player, COOLDOWN_MS)) return;
        for (Player near : player.getLocation().getNearbyPlayers(RANGE)) {
            near.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, TICKS, 0));
            near.addPotionEffect(new PotionEffect(PotionEffectType.CONDUIT_POWER, TICKS, 0));
        }
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_CONDUIT_ACTIVATE, 2f, 0.7f);
        player.getWorld().spawnParticle(Particle.NAUTILUS, player.getLocation().add(0, 1, 0), 60, 2, 1, 2, 0.5);
    }
}
