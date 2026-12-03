package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.Notices;
import dev.grapeofwrath.ardanborn.items.Summons;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Vex;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.List;

/// The Stone of Erech, where Isildur's oath was sworn. Once each night it calls three Shades of the
/// Oathbreakers, who fight for you for a minute and then are gone. They are vexes, turned against the
/// monsters near you, and they never harm a player or a tamed beast.
public final class StoneOfErech extends LoreItem {
    private static final int SHADES = 3;
    private static final long STAY_TICKS = 1200;
    private static final double HUNT_RANGE = 16;
    private final NamespacedKey usedOn = key("night");
    private final NamespacedKey shade = key("shade");

    public StoneOfErech() {
        super("stone_of_erech", "Stone of Erech", TextColor.color(0x9AA6B8), ItemRarity.EPIC,
                Material.PRISMARINE_CRYSTALS, Material.LODESTONE, 1);
    }

    @Override
    protected List<String> flavor() {
        return List.of("A black stone, round as a great globe,", "brought out of Númenor.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Right-click at night: the Dead", "come to fight beside you");
    }

    @Override
    protected void finish(ItemStack item) {
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    @Override
    protected void setUp(Plugin plugin) {
        NamespacedKey key = key("recipe");
        ShapedRecipe recipe = new ShapedRecipe(key, create());
        recipe.shape("BSB", "SLS", "BEB");
        recipe.setIngredient('B', Material.POLISHED_BLACKSTONE);
        recipe.setIngredient('S', Material.SOUL_SAND);
        recipe.setIngredient('L', Material.LODESTONE);
        recipe.setIngredient('E', Material.ECHO_SHARD);
        addRecipe(recipe, key);
        LoreLoot.chest(LoreLoot.tables("chests/ancient_city"), this::create, 0.01);
        LoreLoot.vault(LoreLoot.table("chests/trial_chambers/reward_ominous"), this::create, 0.01);
    }

    /// Which night it is, counted by the world's days, so that it can be called once in each.
    private static long night(World world) {
        // A night runs past midnight into the next day's count, so count from noon.
        return (world.getFullTime() + 12000) / 24000;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onCall(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!is(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !enabled()) return;
        World world = player.getWorld();
        // In the Nether and the End there is no day, and the Dead may be called at any hour.
        boolean hasNight = world.getEnvironment() == World.Environment.NORMAL;
        if (hasNight && !Powers.isNight(world)) {
            Notices.actionBar(player, Component.text("The Dead do not come by day.", NamedTextColor.GRAY));
            return;
        }
        long tonight = night(world);
        Long last = player.getPersistentDataContainer().get(usedOn, PersistentDataType.LONG);
        if (last != null && last == tonight) {
            Notices.actionBar(player, Component.text("The Dead have answered once this night.", NamedTextColor.GRAY));
            return;
        }
        player.getPersistentDataContainer().set(usedOn, PersistentDataType.LONG, tonight);
        Location at = player.getLocation();
        for (int i = 0; i < SHADES; i++) {
            double angle = Math.PI * 2 * i / SHADES;
            Location spot = at.clone().add(Math.cos(angle) * 1.5, 1.5, Math.sin(angle) * 1.5);
            Vex vex = world.spawn(spot, Vex.class, v -> {
                v.setLimitedLifetime(false);
                v.customName(Component.text("Shade of Erech", TextColor.color(0x9AA6B8)));
                v.getPersistentDataContainer().set(shade, PersistentDataType.STRING, player.getUniqueId().toString());
                v.setPersistent(false);
                v.getEquipment().clear();
            });
            Summons.bind(vex, STAY_TICKS);
            vex.getScheduler().runAtFixedRate(Effects.plugin(), _ -> hunt(vex, player), null, 1L, 20L);
            world.spawnParticle(Particle.SOUL, spot, 10, 0.3, 0.4, 0.3, 0.02);
        }
        world.playSound(at, Sound.PARTICLE_SOUL_ESCAPE, 1.5f, 0.6f);
        world.playSound(at, Sound.ENTITY_WARDEN_SONIC_CHARGE, 0.6f, 0.6f);
    }

    /// Each second a Shade turns on the nearest monster to the one who called it.
    private static void hunt(Vex vex, Player caller) {
        if (!caller.isOnline() || caller.getWorld() != vex.getWorld()) return;
        LivingEntity target = vex.getTarget();
        if (target instanceof Enemy && target.isValid() && !Summons.isSummoned(target)) return;
        LivingEntity nearest = null;
        double best = HUNT_RANGE * HUNT_RANGE;
        for (Entity entity : caller.getNearbyEntities(HUNT_RANGE, HUNT_RANGE, HUNT_RANGE)) {
            if (!(entity instanceof Enemy) || !(entity instanceof LivingEntity mob) || Summons.isSummoned(mob)) continue;
            double distance = mob.getLocation().distanceSquared(caller.getLocation());
            if (distance < best) {
                best = distance;
                nearest = mob;
            }
        }
        vex.setTarget(nearest);
    }

    private boolean isShade(Entity entity) {
        return entity instanceof Vex && entity.getPersistentDataContainer().has(shade);
    }

    private static boolean isFriend(Entity entity) {
        return entity instanceof Player || entity instanceof Tameable pet && pet.isTamed();
    }

    /// Shades never turn on players or their beasts, and monsters' own vexes leave the Shades be.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTarget(EntityTargetEvent event) {
        if (isShade(event.getEntity()) && event.getTarget() != null
                && (isFriend(event.getTarget()) || Summons.isSummoned(event.getTarget()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHarm(EntityDamageByEntityEvent event) {
        if (isShade(event.getDamager()) && isFriend(event.getEntity())) event.setCancelled(true);
    }
}
