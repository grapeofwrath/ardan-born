package dev.grapeofwrath.ardanborn.heritage.powers.healer;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityRegainHealthEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Healer: a presence that mends. */
public final class HealingPresence extends BasePower {
    private static final long PULSE_MS = 10_000;
    private static final double AMOUNT = 2.0; // 1 heart
    private final Map<UUID, Long> lastPulse = new HashMap<>();

    public HealingPresence() {
        super("healing_presence", "Healing Presence",
                "Those who are near you are made whole. Every 10 seconds, you and all players within 6 blocks heal 1 heart.");
    }

    @Override
    public void tick(Player p) {
        long now = System.currentTimeMillis();
        Long last = lastPulse.get(p.getUniqueId());
        if (last != null && now - last < PULSE_MS) return;
        lastPulse.put(p.getUniqueId(), now);
        mend(p);
        for (Entity near : p.getNearbyEntities(6, 3, 6)) {
            if (near instanceof Player ally) mend(ally);
        }
    }

    @Override
    public void lose(Player player) {
        lastPulse.remove(player.getUniqueId());
    }

    /// Heals through the regain event, so other powers (e.g. Healer of Imladris) apply.
    private static void mend(Player target) {
        if (target.isDead()) return;
        var attr = target.getAttribute(Attribute.MAX_HEALTH);
        double max = attr == null ? 20.0 : attr.getValue();
        if (target.getHealth() >= max) return;
        target.heal(AMOUNT, EntityRegainHealthEvent.RegainReason.MAGIC);
        target.getWorld().spawnParticle(Particle.HEART, target.getLocation().add(0, 1.8, 0), 2, 0.3, 0.2, 0.3, 0);
    }
}
