package dev.grapeofwrath.ardanborn.heritage.powers.great_eagle;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.util.Vector;

/// Great Eagle: the winds bear you up. Called on while gliding (sneak), or from a leap ([Winged]'s double
/// jump while looking up); both share one cooldown.
public final class GiftOfTheWinds extends BasePower {
    public static final String ID = "gift_of_the_winds";
    private static final long COOLDOWN_MS = 30_000;
    /// Upward speed of the lift: about 20 blocks.
    private static final double LIFT = 2.0;
    /// How steeply up a player must look for a double jump to call the winds (pitch is negative upward).
    public static final float LOOK_UP_PITCH = -60f;
    private static final Cooldown cooldown = Cooldown.forPower("Gift of the Winds");

    public GiftOfTheWinds() {
        super(ID, "Gift of the Winds",
                "Manwë's winds are at your call. Look to the sky and leap twice, or sneak while you glide, and they bear you up some 20 blocks; but 30 seconds must pass ere they come again.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerToggleSneakEvent.class, PlayerToggleSneakEvent::getPlayer, (p, e) -> {
            if (e.isSneaking() && p.isGliding()) tryLift(p);
        });
    }

    /// Lifts the player if they have this power and it is ready. True if they were lifted.
    public static boolean tryLift(Player p) {
        if (!PlayerHeritage.has(p, ID) || !cooldown.tryUse(p, COOLDOWN_MS)) return false;
        Vector velocity = p.getVelocity();
        p.setVelocity(velocity.setY(Math.max(velocity.getY(), 0) + LIFT));
        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 20, 0.4, 0.2, 0.4, 0.05);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 0.8f, 1.2f);
        return true;
    }
}
