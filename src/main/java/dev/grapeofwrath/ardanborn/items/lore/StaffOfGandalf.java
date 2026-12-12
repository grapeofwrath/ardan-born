package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.List;

/// The staff of Gandalf the Grey. Right-click: the shadow is driven back. Hostile creatures within 6 blocks take
/// 3 hearts of damage and are thrown back and revealed; the undead take twice as much and are set alight.
public final class StaffOfGandalf extends LoreItem {
    private static final long COOLDOWN_MS = 30_000;
    private static final double RANGE = 6;
    private static final double DAMAGE = 6.0;
    private static final double UNDEAD_DAMAGE = 12.0;
    private final Cooldown cooldown = new Cooldown();

    public StaffOfGandalf() {
        super("staff_of_gandalf", "Staff of Gandalf", TextColor.color(0xC9CED6), ItemRarity.RARE,
                Material.PRISMARINE_CRYSTALS, Material.BLAZE_ROD, 1);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Gandalf the Grey, servant of", "the Secret Fire.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Right-click: the shadow is driven", "back, and the undead are burned");
    }

    @Override
    protected void finish(ItemStack item) {
        item.setData(io.papermc.paper.datacomponent.DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    @Override
    protected void setUp(Plugin plugin) {
        NamespacedKey key = key("recipe");
        ShapedRecipe recipe = new ShapedRecipe(key, create());
        recipe.shape("BGB", "DID", "BRB");
        recipe.setIngredient('B', Material.GLOWSTONE);
        recipe.setIngredient('G', Material.GOLD_BLOCK);
        recipe.setIngredient('D', Material.DIAMOND);
        recipe.setIngredient('I', Material.GLOW_INK_SAC);
        recipe.setIngredient('R', Material.BLAZE_ROD);
        addRecipe(recipe, key);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !Powers.isRightClick(event.getAction())) return;
        Player player = event.getPlayer();
        if (!holds(player)) return;
        event.setCancelled(true);
        if (!cooldown.tryUse(player, COOLDOWN_MS)) return;
        World world = player.getWorld();
        world.spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 60, 2.5, 0.8, 2.5, 0.05);
        world.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.4f);
        for (Entity near : player.getNearbyEntities(RANGE, 3, RANGE)) {
            if (!(near instanceof Monster monster)) continue;
            boolean undead = Powers.UNDEAD.contains(monster.getType());
            // Magic, not a melee hit, so melee powers (Cleave, Wrath of the Noldor...) don't apply.
            Effects.strike(monster, undead ? UNDEAD_DAMAGE : DAMAGE, player, DamageType.INDIRECT_MAGIC);
            Vector away = monster.getLocation().toVector().subtract(player.getLocation().toVector()).setY(0);
            if (away.lengthSquared() > 0) monster.setVelocity(away.normalize().multiply(1.2).setY(0.35));
            Powers.effect(monster, PotionEffectType.GLOWING, 100, 0);
            if (undead) monster.setFireTicks(80);
        }
    }
}
