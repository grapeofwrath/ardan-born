package dev.grapeofwrath.ardanborn.heritage.powers.beastfriend;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.PolarBear;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wolf;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/// Beastfriend: the wild beasts take up their friend's quarrel. When a Beastfriend strikes a hostile mob, the
/// untamed wolves, foxes and polar bears within 16 blocks set upon it for 20 seconds; and when none is near, once
/// in 2 minutes a beast of the land comes at the call, fights for 20 seconds, and goes. On a full-moon night three
/// come, whether or not others are near, and stay 40 seconds; and the call is ready again after 1 minute.
public final class WildAllies extends BasePower {
    private static final double RANGE = 16;
    private static final int FIGHT_SECONDS = 20;
    private static final long CALL_COOLDOWN_MS = 120_000;
    /// How many come at the call under the full moon.
    private static final int MOON_PACK = 3;
    /// On a called beast: it leaves when its time is up, and drops nothing.
    private static final NamespacedKey CALLED = Keys.key("wild_ally");
    private static final Cooldown CALL = Cooldown.forPower("Wild Allies");

    public WildAllies() {
        super("wild_allies", "Wild Allies",
                "The beasts of the wild hear your call. When you strike a hostile mob, the wild wolves, foxes and polar bears within 16 blocks take up the fight for 20 seconds; and if none is near, once in 2 minutes a beast of the land answers, fights beside you for 20 seconds, and departs. Under the full moon three answer, though others be near, and stay twice as long; and they may be called again after 1 minute.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDamageByEntityEvent.class, Powers::meleeBy, (p, e) -> {
            if (!(e.getEntity() instanceof LivingEntity foe) || !(foe instanceof Enemy) || foe instanceof Player) return;
            List<Mob> allies = new ArrayList<>();
            for (Entity near : p.getNearbyEntities(RANGE, RANGE / 2, RANGE)) {
                if (near instanceof Mob beast && isWild(beast)) allies.add(beast);
            }
            for (Mob beast : allies) fight(beast, foe, FIGHT_SECONDS);
            // Under the full moon a pack of 3 comes, though others are near; they stay twice as long, and the call
            // is ready again in half the time.
            boolean moon = Powers.isFullMoonNight(p.getWorld());
            if (!moon && !allies.isEmpty()) return;
            if (!CALL.tryUseQuiet(p, moon ? CALL_COOLDOWN_MS / 2 : CALL_COOLDOWN_MS)) return;
            int seconds = moon ? FIGHT_SECONDS * 2 : FIGHT_SECONDS;
            for (int i = 0; i < (moon ? MOON_PACK : 1); i++) fight(call(p, seconds), foe, seconds);
        });
        hooks.always(EntityDeathEvent.class, e -> {
            if (!e.getEntity().getPersistentDataContainer().has(CALLED)) return;
            e.getDrops().clear();
            e.setDroppedExp(0);
        });
    }

    /// A wolf, fox or polar bear (or a called beast) that no one has tamed.
    private static boolean isWild(Mob beast) {
        if (beast instanceof Tameable pet && pet.isTamed()) return false;
        return beast instanceof Wolf || beast instanceof Fox || beast instanceof PolarBear
                || beast.getPersistentDataContainer().has(CALLED);
    }

    /// The beast of the land where the player stands, a few blocks off.
    private static Mob call(Player p, int seconds) {
        String biome = p.getLocation().getBlock().getBiome().getKey().getKey();
        EntityType type = biome.contains("taiga") ? EntityType.FOX
                : biome.contains("snow") || biome.contains("frozen") || biome.contains("ice") ? EntityType.POLAR_BEAR
                : biome.contains("jungle") ? EntityType.OCELOT
                : EntityType.WOLF;
        double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        Location at = p.getLocation().add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3);
        at = at.getWorld().getHighestBlockAt(at).getLocation().add(0.5, 1, 0.5);
        if (Math.abs(at.getY() - p.getY()) > 4) at = p.getLocation();
        Mob beast = (Mob) p.getWorld().spawnEntity(at, type);
        // Never saved with the chunk, so a restart or unload can't leave one behind.
        beast.setPersistent(false);
        beast.setRemoveWhenFarAway(false);
        beast.getPersistentDataContainer().set(CALLED, PersistentDataType.BYTE, (byte) 1);
        beast.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, beast.getLocation().add(0, 0.6, 0), 15, 0.4, 0.4, 0.4, 0);
        beast.getWorld().playSound(beast.getLocation(), Sound.ENTITY_WOLF_GROWL, 0.8f, 1.1f);
        beast.getScheduler().runDelayed(Effects.plugin(), _ -> depart(beast), null, seconds * 20L);
        return beast;
    }

    /// The beast hunts the foe, held to it each second, until the time runs out or the foe falls.
    private static void fight(Mob beast, LivingEntity foe, int seconds) {
        if (!beast.isValid() || !foe.isValid() || foe.isDead()) {
            if (beast.isValid() && beast.getTarget() == foe) beast.setTarget(null);
            return;
        }
        if (seconds <= 0) {
            if (beast.getTarget() == foe) beast.setTarget(null);
            return;
        }
        if (beast.getTarget() != foe) beast.setTarget(foe);
        beast.getScheduler().runDelayed(Effects.plugin(), _ -> fight(beast, foe, seconds - 1), null, 20L);
    }

    private static void depart(Mob beast) {
        if (!beast.isValid()) return;
        beast.getWorld().spawnParticle(Particle.POOF, beast.getLocation().add(0, 0.5, 0), 12, 0.3, 0.3, 0.3, 0.02);
        beast.remove();
    }
}
