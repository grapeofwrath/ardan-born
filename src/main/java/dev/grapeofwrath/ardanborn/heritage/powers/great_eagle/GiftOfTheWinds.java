package dev.grapeofwrath.ardanborn.heritage.powers.great_eagle;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.util.Vector;

/** Great Eagle: the winds bear you up. */
public final class GiftOfTheWinds extends BasePower {
    private static final long COOLDOWN_MS = 30_000;
    /// Upward speed of the launch: about 20 blocks.
    private static final double LIFT = 2.0;
    private final Cooldown cooldown = Cooldown.forPower("Gift of the Winds");

    public GiftOfTheWinds() {
        super("gift_of_the_winds", "Gift of the Winds",
                "Manwë's winds are at your call. Sneak while you glide, and they bear you up some 20 blocks; but 30 seconds must pass ere they come again.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerToggleSneakEvent.class, PlayerToggleSneakEvent::getPlayer, (p, e) -> {
            if (!e.isSneaking() || !p.isGliding()) return;
            if (!cooldown.tryUse(p, COOLDOWN_MS)) return;
            Vector velocity = p.getVelocity();
            p.setVelocity(velocity.setY(Math.max(velocity.getY(), 0) + LIFT));
            p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 20, 0.4, 0.2, 0.4, 0.05);
            p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 0.8f, 1.2f);
        });
    }
}
