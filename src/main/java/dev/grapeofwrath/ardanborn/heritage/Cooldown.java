package dev.grapeofwrath.ardanborn.heritage;

import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.Notices;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/// A per-player cooldown in milliseconds.
///
/// One made with [#forPower] belongs to a heritage power: its length is scaled by `heritage.cooldown-multiplier`,
/// and when a long one (30 seconds or more) runs out the player is told, with a soft chime. A plain one, as race
/// items and armor use, is neither.
public final class Cooldown {
    private static final long CHIME_FROM_MS = 30_000;

    private final Map<UUID, Long> until = new HashMap<>();
    private final @Nullable String power;

    public Cooldown() {
        this.power = null;
    }

    private Cooldown(String power) {
        this.power = power;
    }

    /** A cooldown of the power with this title. */
    public static Cooldown forPower(String title) {
        return new Cooldown(title);
    }

    public boolean tryUse(Player p, long ms) {
        long now = System.currentTimeMillis();
        Long end = until.get(p.getUniqueId());
        if (end != null && end > now) {
            long left = (end - now + 999) / 1000;
            Notices.actionBar(p, Component.text("Ready in " + left + "s", NamedTextColor.GRAY));
            return false;
        }
        start(p, now, ms);
        return true;
    }

    /** Same as tryUse but silent (for passive triggers). */
    public boolean tryUseQuiet(Player p, long ms) {
        long now = System.currentTimeMillis();
        Long end = until.get(p.getUniqueId());
        if (end != null && end > now) return false;
        start(p, now, ms);
        return true;
    }

    /** Milliseconds until it is ready for this player; 0 if it is. */
    public long remaining(Player p) {
        Long end = until.get(p.getUniqueId());
        return end == null ? 0 : Math.max(0, end - System.currentTimeMillis());
    }

    /** Makes it ready again for this player. */
    public void reset(Player p) {
        until.remove(p.getUniqueId());
    }

    private void start(Player p, long now, long ms) {
        long length = power == null ? ms : Math.round(ms * PlayerHeritage.cooldownMultiplier());
        long end = now + length;
        until.put(p.getUniqueId(), end);
        if (power == null || length < CHIME_FROM_MS) return;
        p.getScheduler().runDelayed(Effects.plugin(), _ -> {
            // Not if it was reset, or used again, in the meantime.
            if (!p.isOnline() || !Long.valueOf(end).equals(until.get(p.getUniqueId()))) return;
            p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.3f);
            Notices.actionBar(p, Component.text(power + " is ready.", NamedTextColor.GRAY));
        }, null, Math.max(1, length / 50));
    }
}
