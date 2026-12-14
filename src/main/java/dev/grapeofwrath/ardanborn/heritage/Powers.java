package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityEvent;
import org.jetbrains.annotations.Nullable;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.EnumSet;
import java.util.Set;

/// Helpers shared by powers, and by the race items and armor that answer to them.
public final class Powers {
    private Powers() {}

    /** The undead, servants of the Shadow. */
    public static final Set<EntityType> UNDEAD = EnumSet.of(
            EntityType.ZOMBIE, EntityType.ZOMBIE_VILLAGER, EntityType.HUSK, EntityType.DROWNED,
            EntityType.ZOMBIFIED_PIGLIN, EntityType.ZOGLIN, EntityType.ZOMBIE_HORSE,
            EntityType.SKELETON, EntityType.STRAY, EntityType.BOGGED, EntityType.WITHER_SKELETON,
            EntityType.SKELETON_HORSE, EntityType.WITHER, EntityType.PHANTOM);

    /** The creatures of the Nether that aren't undead. */
    public static final Set<EntityType> NETHER = EnumSet.of(
            EntityType.BLAZE, EntityType.GHAST, EntityType.MAGMA_CUBE,
            EntityType.HOGLIN, EntityType.PIGLIN, EntityType.PIGLIN_BRUTE);

    /** Damage no power softens. */
    public static final Set<EntityDamageEvent.DamageCause> UNSOFTENED = EnumSet.of(
            EntityDamageEvent.DamageCause.VOID,
            EntityDamageEvent.DamageCause.SUICIDE,
            EntityDamageEvent.DamageCause.KILL,
            EntityDamageEvent.DamageCause.CUSTOM);

    /** An ambient, particle-free effect that shows its icon. */
    public static void effect(LivingEntity target, PotionEffectType type, int ticks, int amplifier) {
        target.addPotionEffect(new PotionEffect(type, ticks, amplifier, true, false, true));
    }

    public static boolean isMelee(EntityDamageByEntityEvent e) {
        return e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK;
    }

    /** The player who struck this melee blow, or null. */
    public static @Nullable Player meleeBy(EntityDamageByEntityEvent e) {
        return e.getDamager() instanceof Player p && isMelee(e) ? p : null;
    }

    /** Forests, taigas, jungles and groves: the Silvan Elves' home ground. */
    public static boolean inWoodland(Player p) {
        String biome = p.getLocation().getBlock().getBiome().getKey().getKey();
        return biome.contains("forest") || biome.contains("taiga") || biome.contains("jungle")
                || biome.contains("grove") || biome.contains("woods");
    }

    /** Deep, unlit places: below sea level and out of the sky's light. */
    public static boolean inTheDeep(Player p) {
        return p.getLocation().getBlockY() < 50 && p.getLocation().getBlock().getLightFromSky() < 4;
    }

    /** The Overworld's night, as the Beornings' Moonbound counts it. */
    public static boolean isNight(World world) {
        if (world.getEnvironment() != World.Environment.NORMAL) return false;
        long time = world.getTime();
        return time >= 13000 && time <= 23000;
    }

    /// The moon's phase, as the sky shows it: 0 is full, 1-3 waning, 4 dark (new), 5-7 waxing.
    public static int moonPhase(World world) {
        return (int) ((world.getFullTime() / 24000L) % 8L);
    }

    /** Night in the Overworld, under a full moon (whatever is overhead). */
    public static boolean isFullMoonNight(World world) {
        return isNight(world) && moonPhase(world) == 0;
    }

    /** Nights from this one until the moon is full: 0 on a full-moon night. */
    public static int nightsUntilFullMoon(World world) {
        return (8 - moonPhase(world)) % 8;
    }

    /// Each reads after "the moon is", so the quarters say "at its".
    private static final String[] MOON_PHASES = {"full", "waning gibbous", "at its last quarter", "waning crescent",
            "dark", "waxing crescent", "at its first quarter", "waxing gibbous"};

    public static String moonPhaseName(World world) {
        return MOON_PHASES[moonPhase(world)];
    }

    /** The entity of an entity event, if it is a player. */
    public static @Nullable Player self(EntityEvent e) {
        return e.getEntity() instanceof Player p ? p : null;
    }

    public static boolean isRightClick(Action a) {
        return a == Action.RIGHT_CLICK_AIR || a == Action.RIGHT_CLICK_BLOCK;
    }
}
