package dev.grapeofwrath.ardanborn.heritage.powers.ranger;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.Bukkit;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Ranger. */
public final class HuntPrey extends BasePower {
    private static final long PREY_MS = 60_000;
    private static final int PREY_TICKS = 1200;
    private static final double PREY_BONUS = 1.2;
    /// Under the full moon (Hunter's Moon): more damage, and twice as long a mark.
    private static final double MOON_BONUS = 1.4;

    private record Prey(UUID target, long until) {}

    private final Map<UUID, Prey> prey = new HashMap<>();

    public HuntPrey() {
        super("hunt_prey", "Hunt Prey",
                "The creature that your arrow last struck becomes your prey for 60 seconds. It glows, and whatever hurt you deal it is 20% greater.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageByEntityEvent.class,
                e -> e.getDamager() instanceof Player p ? p
                        : e.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p ? p : null,
                (p, e) -> {
                    if (!(e.getEntity() instanceof LivingEntity victim) || victim instanceof Player) return;
                    Prey current = prey.get(p.getUniqueId());
                    long now = System.currentTimeMillis();
                    if (current != null && current.target().equals(victim.getUniqueId()) && now < current.until()) {
                        e.setDamage(e.getDamage() * (HuntersMoon.active(p) ? MOON_BONUS : PREY_BONUS));
                    }
                    if (!(e.getDamager() instanceof Arrow)) return;
                    // An arrow marks (or re-marks) the prey.
                    if (current != null && !current.target().equals(victim.getUniqueId())
                            && Bukkit.getEntity(current.target()) instanceof LivingEntity old) {
                        old.removePotionEffect(PotionEffectType.GLOWING);
                    }
                    int length = HuntersMoon.active(p) ? 2 : 1;
                    prey.put(p.getUniqueId(), new Prey(victim.getUniqueId(), now + PREY_MS * length));
                    Powers.effect(victim, PotionEffectType.GLOWING, PREY_TICKS * length, 0);
                });
    }

    @Override
    public void lose(Player player) {
        prey.remove(player.getUniqueId());
    }
}
