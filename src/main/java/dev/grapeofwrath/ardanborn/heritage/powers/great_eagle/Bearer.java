package dev.grapeofwrath.ardanborn.heritage.powers.great_eagle;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffectType;

import java.util.logging.Logger;

/// Great Eagle: as Gwaihir bore Gandalf from Orthanc, and Frodo and Sam from the Mountain. All riders sit on
/// the Eagle itself, up to `great-eagle.bearer-riders`.
public final class Bearer extends BasePower {
    public static final String ID = "bearer";
    private static final int AFTER_TICKS = 100; // 5 seconds
    private static final int UNLIMITED = Integer.MAX_VALUE;
    /// How many may ride at once.
    private static int riders = 1;

    public Bearer() {
        super(ID, "Bearer", description(riders));
    }

    /// Reads the rider limit: a number, or -1 for no limit. Called before the powers are made, since the
    /// description names it. The older `unlimited` is still read, so configs written before -1 keep working.
    public static void loadConfig(FileConfiguration config, Logger log) {
        String value = config.getString("great-eagle.bearer-riders", "1").strip();
        if (value.equalsIgnoreCase("unlimited")) {
            riders = UNLIMITED;
            return;
        }
        try {
            int limit = Integer.parseInt(value);
            riders = limit == -1 ? UNLIMITED : Math.max(1, limit);
        } catch (NumberFormatException e) {
            log.warning("great-eagle.bearer-riders must be a number, or -1 for no limit, not \"" + value + "\"; using 1.");
            riders = 1;
        }
    }

    private static String description(int riders) {
        String bear;
        if (riders == 1) {
            bear = "so you may bear another. A player who right-clicks you rides";
        } else if (riders == UNLIMITED) {
            bear = "so you may bear others, as many as will come. Players who right-click you ride";
        } else {
            bear = "so you may bear others, as many as " + riders + " at once. Players who right-click you ride";
        }
        return "As Gwaihir bore the Ring-bearer out of the ruin of the Mountain, " + bear
                + " upon your back, even as you glide; and while you carry them, and for 5 seconds after, they fall softly and take no hurt from falling.";
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(PlayerInteractEntityEvent.class,
                e -> e.getHand() == EquipmentSlot.HAND && e.getRightClicked() instanceof Player eagle ? eagle : null,
                (eagle, e) -> {
                    Player rider = e.getPlayer();
                    if (rider.isInsideVehicle() || eagle.isInsideVehicle()) return;
                    if (eagle.getPassengers().size() >= riders) return;
                    if (eagle.addPassenger(rider)) e.setCancelled(true);
                });
        // While carried, and when let down: no fall damage, and a soft descent.
        hooks.always(EntityDamageEvent.class, e -> {
            if (e.getCause() != EntityDamageEvent.DamageCause.FALL) return;
            if (e.getEntity() instanceof Player rider && rider.getVehicle() instanceof Player eagle
                    && PlayerHeritage.has(eagle, ID)) e.setCancelled(true);
        });
        hooks.always(EntityDismountEvent.class, e -> {
            if (e.getEntity() instanceof Player rider && e.getDismounted() instanceof Player eagle
                    && PlayerHeritage.has(eagle, ID)) {
                Powers.effect(rider, PotionEffectType.SLOW_FALLING, AFTER_TICKS, 0);
            }
        });
    }

    @Override
    public void tick(Player eagle) {
        for (Entity passenger : eagle.getPassengers()) {
            if (passenger instanceof Player rider) Powers.effect(rider, PotionEffectType.SLOW_FALLING, 40, 0);
        }
    }

    @Override
    public void lose(Player eagle) {
        for (Entity passenger : eagle.getPassengers()) {
            if (passenger instanceof Player) eagle.removePassenger(passenger);
        }
    }
}
