package dev.grapeofwrath.ardanborn.armor.effects;

import dev.grapeofwrath.ardanborn.armor.ArmorTier;
import dev.grapeofwrath.ardanborn.armor.PieceEffect;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// Boots: sneak in the air for a second leap. Eagles landing from a glide or a fall throw a gust about them.
///
/// Sneaking while gliding is left alone: for the Eagles it is [dev.grapeofwrath.ardanborn.heritage.powers.great_eagle.GiftOfTheWinds],
/// and the forward thrust is [dev.grapeofwrath.ardanborn.heritage.powers.great_eagle.SkyLance].
public final class UpdraftEffect extends PieceEffect implements Listener {
    private static final long LEAP_COOLDOWN_MS = 8_000;
    private static final long GUST_COOLDOWN_MS = 8_000;
    private static final double GUST_RANGE = 4;
    private static final double GUST_STRENGTH = 1.2;
    private static final float GUST_FALL = 3;

    private static final class Flight {
        float fallen;
        boolean glided;
    }

    private final Cooldown leapCooldown = new Cooldown();
    private final Cooldown gustCooldown = new Cooldown();
    private final Map<UUID, Flight> flights = new HashMap<>();

    public UpdraftEffect(String setId) {
        super("updraft", "Updraft", setId, EquipmentSlot.FEET, PlayerHeritage.GREAT_EAGLE);
    }

    @Override
    protected List<String> lines() {
        return List.of("Sneak in mid-air and you leap again", "Eagles: landing, a gust drives foes back");
    }

    @EventHandler(ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        if (!event.isSneaking() || player.isOnGround() || player.isFlying() || player.isInsideVehicle()) return;
        if (player.isGliding() || player.isInWater() || player.isInLava() || player.isClimbing()) return;
        if (!worn(player)) return;
        if (!leapCooldown.tryUse(player, LoreWiseEffect.shorten(player, LEAP_COOLDOWN_MS))) return;
        Vector look = player.getLocation().getDirection();
        player.setVelocity(look.setY(0).multiply(0.4).setY(0.7));
        player.setFallDistance(0);
        player.getWorld().spawnParticle(Particle.GUST, player.getLocation(), 1);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BREEZE_JUMP, 0.8f, 1.2f);
    }

    /// Eagles only: watches each flight, and on landing from a glide or a fall of 3 blocks or more, throws the
    /// monsters about them back.
    @Override
    public void tick(Player player, ArmorTier tier) {
        if (!own(player)) {
            flights.remove(player.getUniqueId());
            return;
        }
        Flight flight = flights.computeIfAbsent(player.getUniqueId(), _ -> new Flight());
        if (!player.isOnGround()) {
            flight.fallen = Math.max(flight.fallen, player.getFallDistance());
            flight.glided |= player.isGliding();
            return;
        }
        boolean landed = flight.glided || flight.fallen >= GUST_FALL;
        flight.fallen = 0;
        flight.glided = false;
        if (!landed) return;
        Location at = player.getLocation();
        List<LivingEntity> foes = Effects.enemiesNear(at, GUST_RANGE);
        // A landing with no foe about spends nothing.
        if (foes.isEmpty() || !gustCooldown.tryUseQuiet(player, LoreWiseEffect.shorten(player, GUST_COOLDOWN_MS))) return;
        for (LivingEntity foe : foes) Effects.push(foe, at, GUST_STRENGTH);
        player.getWorld().spawnParticle(Particle.GUST_EMITTER_SMALL, at, 1);
        // The burst of a breeze's wind charge.
        player.getWorld().playSound(at, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1.0f, 1.0f);
    }

    @Override
    public void onUnequip(Player player) {
        flights.remove(player.getUniqueId());
    }
}
