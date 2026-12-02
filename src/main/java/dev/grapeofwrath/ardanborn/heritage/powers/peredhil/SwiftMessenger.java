package dev.grapeofwrath.ardanborn.heritage.powers.peredhil;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffectType;

/** Peredhil: Glorfindel's ride to the Ford of Bruinen. */
public final class SwiftMessenger extends BasePower {
    public SwiftMessenger() {
        super("swift_messenger", "Swift Messenger",
                "So rode Glorfindel to the Ford: the horses, donkeys and mules that bear you run the faster, and falls do them no hurt.");
    }

    @Override
    public void tick(Player p) {
        if (p.getVehicle() instanceof AbstractHorse mount) Powers.effect(mount, PotionEffectType.SPEED, 60, 0);
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageEvent.class, SwiftMessenger::rider, (_, e) -> {
            if (e.getCause() == EntityDamageEvent.DamageCause.FALL) e.setCancelled(true);
        });
    }

    /// A player riding the horse that fell who has this power.
    private static Player rider(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof AbstractHorse mount)) return null;
        for (Entity rider : mount.getPassengers()) {
            if (rider instanceof Player player && PlayerHeritage.has(player, "swift_messenger")) return player;
        }
        return null;
    }
}
