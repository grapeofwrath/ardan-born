package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Notices;
import dev.grapeofwrath.ardanborn.items.UniqueRelics;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/// A Silmaril, one of the three jewels of Fëanor, in which the light of the Two Trees was caught. Only one is
/// in the world, kept so by [UniqueRelics] as the unique rings are. Held in either hand, its light is about
/// you, and the undead near you burn; but it burns the hands of those who serve the dark (the Uruk-hai).
public final class Silmaril extends LoreItem {
    public static final String ID = "silmaril";
    private static final double BURN_RANGE = 8;
    private static final int BURN_TICKS = 60;
    /// What a servant of the dark takes each second for holding it: a heart.
    private static final double SEARING = 2;
    private static final Component CRUMBLED =
            Component.text("The jewel's light is gone out, as it were never here…", NamedTextColor.DARK_GRAY)
                    .decoration(TextDecoration.ITALIC, true);

    public Silmaril() {
        super(ID, "Silmaril", TextColor.color(0xFFF6D8), ItemRarity.EPIC, Material.PRISMARINE_CRYSTALS,
                Material.END_CRYSTAL, 1);
    }

    @Override
    protected List<String> flavor() {
        return List.of("In it the light of the Two Trees", "lives, and it burns the unholy.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Held: its light is about you, and", "the undead near you burn");
    }

    /// Each one made is the current one: it gets the generation, and is recorded as existing.
    @Override
    protected void finish(ItemStack item) {
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        UniqueRelics.stamp(ID, item);
    }

    /// One to be found, or null while it is in the world.
    private @Nullable ItemStack findable() {
        return UniqueRelics.exists(ID) ? null : create();
    }

    @Override
    protected void setUp(Plugin plugin) {
        UniqueRelics.register(plugin);
        UniqueRelics.addKind(item -> is(item) ? ID : null, CRUMBLED);
        LoreLoot.chest(LoreLoot.table("chests/end_city_treasure"), this::findable, 0.005);
        LoreLoot.mob(EntityType.ELDER_GUARDIAN, this::findable, 0.005);
        Bukkit.getScheduler().runTaskTimer(plugin, this::shine, 20L, 20L);
    }

    private boolean holds(Player player, ItemStack item) {
        return is(item) && !UniqueRelics.isStale(item) && enabled();
    }

    /// Once a second, for each who holds it.
    private void shine() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!holds(player, player.getInventory().getItemInMainHand())
                    && !holds(player, player.getInventory().getItemInOffHand())) continue;
            if (PlayerHeritage.is(player, PlayerHeritage.URUK_HAI)) {
                player.damage(SEARING, DamageSource.builder(DamageType.ON_FIRE).build());
                Notices.actionBar(player, Component.text("The jewel sears your hand.", NamedTextColor.RED));
                continue;
            }
            player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 220, 0, true, false, false));
            player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1.2, 0), 3, 0.3, 0.4, 0.3, 0.01);
            for (Entity entity : player.getNearbyEntities(BURN_RANGE, BURN_RANGE, BURN_RANGE)) {
                if (entity instanceof LivingEntity undead && Powers.UNDEAD.contains(undead.getType())) {
                    undead.setFireTicks(Math.max(undead.getFireTicks(), BURN_TICKS));
                }
            }
        }
    }

    /** For `/ardanborn ring release silmaril`: sends it back to be found again. */
    public static void release() {
        UniqueRelics.releaseNow(ID);
    }
}
