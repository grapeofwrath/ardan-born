package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.items.Effects;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.AbstractSkeleton;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Spider;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/// The Dragon-helm of Dor-lómin, heirloom of the House of Hador, which Húrin's son wore against Glaurung. A
/// netherite helmet in all but name: fire harms its wearer less, and the lesser monsters (zombies, skeletons
/// and spiders) sometimes falter and fall back from them.
public final class DragonHelm extends LoreItem {
    private static final double LESS_FIRE = 0.3;
    private static final double DREAD_RANGE = 6;
    /// The chance, each second, that a lesser monster near the wearer falters.
    private static final double DREAD_CHANCE = 0.15;
    private static final Set<EntityDamageEvent.DamageCause> FIRE = EnumSet.of(EntityDamageEvent.DamageCause.FIRE,
            EntityDamageEvent.DamageCause.FIRE_TICK, EntityDamageEvent.DamageCause.LAVA,
            EntityDamageEvent.DamageCause.HOT_FLOOR, EntityDamageEvent.DamageCause.CAMPFIRE,
            EntityDamageEvent.DamageCause.DRAGON_BREATH);

    public DragonHelm() {
        super("dragon_helm_of_dor_lomin", "Dragon-helm of Dor-lómin", TextColor.color(0xD4A23A), ItemRarity.EPIC,
                Material.NETHERITE_HELMET, null, 1);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Upon its crest was set in defiance", "the image of Glaurung the dragon.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Fire burns you less, and the", "lesser servants of the dark", "quail before you");
    }

    @Override
    protected void finish(ItemStack item) {
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    @Override
    protected void setUp(Plugin plugin) {
        LoreLoot.mob(EntityType.WITHER, this::create, 0.10);
        LoreLoot.mob(EntityType.ENDER_DRAGON, this::create, 0.05);
        LoreLoot.chest(LoreLoot.tables("chests/ancient_city"), this::create, 0.005);
        LoreLoot.chest(LoreLoot.table("chests/end_city_treasure"), this::create, 0.005);
        LoreLoot.chest(LoreLoot.table("chests/bastion_treasure"), this::create, 0.005);
        Bukkit.getScheduler().runTaskTimer(plugin, this::dread, 20L, 20L);
    }

    private boolean wears(Player player) {
        return is(player.getInventory().getHelmet()) && enabled();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && FIRE.contains(event.getCause()) && wears(player)) {
            event.setDamage(event.getDamage() * (1 - LESS_FIRE));
        }
    }

    /// Once a second, each lesser monster near a wearer may lose heart: it forgets its target and is thrust
    /// back a little.
    private void dread() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!wears(player)) continue;
            for (var entity : player.getNearbyEntities(DREAD_RANGE, DREAD_RANGE / 2, DREAD_RANGE)) {
                if (!(entity instanceof Zombie || entity instanceof AbstractSkeleton || entity instanceof Spider)) continue;
                if (!(entity instanceof Mob mob) || random.nextDouble() >= DREAD_CHANCE) continue;
                if (player.equals(mob.getTarget())) mob.setTarget(null);
                Effects.push(mob, player.getLocation(), 0.6);
            }
        }
    }

    /// Race templates can't be set upon it; armor trims can.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSmith(PrepareSmithingEvent event) {
        if (is(event.getInventory().getInputEquipment()) && CustomItems.isCustom(event.getInventory().getInputTemplate())) {
            event.setResult(null);
        }
    }
}
