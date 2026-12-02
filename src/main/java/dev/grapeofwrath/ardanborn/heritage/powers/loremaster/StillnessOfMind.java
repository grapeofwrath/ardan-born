package dev.grapeofwrath.ardanborn.heritage.powers.loremaster;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Loremaster: in stillness the mind mends the body. */
public final class StillnessOfMind extends BasePower {
    private static final long STILL_MS = 3_000;
    private static final int REGEN_TICKS = 40;
    /// How far counts as moving, in blocks along any axis. Turning the head doesn't count.
    private static final double MOVED = 0.05;
    private final Map<UUID, Long> movedAt = new HashMap<>();

    public StillnessOfMind() {
        super("stillness_of_mind", "Stillness of Mind",
                "In stillness the wise gather their strength. When you have stood unmoving for 3 seconds you have Regeneration, until you stir.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(PlayerMoveEvent.class, PlayerMoveEvent::getPlayer, (p, e) -> {
            Location from = e.getFrom();
            Location to = e.getTo();
            if (Math.abs(from.getX() - to.getX()) <= MOVED && Math.abs(from.getY() - to.getY()) <= MOVED
                    && Math.abs(from.getZ() - to.getZ()) <= MOVED) return;
            movedAt.put(p.getUniqueId(), System.currentTimeMillis());
            stopOwn(p);
        });
    }

    @Override
    public void tick(Player p) {
        long since = System.currentTimeMillis() - movedAt.computeIfAbsent(p.getUniqueId(), _ -> System.currentTimeMillis());
        if (since < STILL_MS) return;
        PotionEffect current = p.getPotionEffect(PotionEffectType.REGENERATION);
        // Never cut short a stronger or longer Regeneration from a potion.
        if (current != null && !ours(current)) return;
        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, REGEN_TICKS, 0, true, false, true));
    }

    @Override
    public void lose(Player player) {
        movedAt.remove(player.getUniqueId());
        stopOwn(player);
    }

    private static void stopOwn(Player p) {
        PotionEffect current = p.getPotionEffect(PotionEffectType.REGENERATION);
        if (current != null && ours(current)) p.removePotionEffect(PotionEffectType.REGENERATION);
    }

    private static boolean ours(PotionEffect effect) {
        return effect.isAmbient() && effect.getAmplifier() == 0 && effect.getDuration() <= REGEN_TICKS;
    }
}
