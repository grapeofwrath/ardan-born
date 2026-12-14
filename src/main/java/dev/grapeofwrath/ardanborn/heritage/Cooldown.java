package dev.grapeofwrath.ardanborn.heritage;

import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.Notices;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/// A per-player cooldown in milliseconds.
///
/// One made with [#forPower] belongs to a heritage power: its length is scaled by `heritage.cooldown-multiplier`,
/// and when a long one (30 seconds or more) runs out the player is told, with a soft chime. A plain one, as race
/// items and armor use, is neither.
///
/// Every cooldown is known to [#active] and [#clearAll], for `/ardanborn cooldowns`.
public final class Cooldown {
    private static final long CHIME_FROM_MS = 30_000;
    /// Every cooldown made, held weakly.
    private static final Set<Cooldown> ALL = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private final Map<UUID, Long> until = new HashMap<>();
    private final @Nullable String power;
    /// The power's title, or for a plain one the class that made it.
    private final String name;

    public Cooldown() {
        this.power = null;
        this.name = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).getCallerClass().getSimpleName();
        ALL.add(this);
    }

    private Cooldown(String power) {
        this.power = power;
        this.name = power;
        ALL.add(this);
    }

    /// Each cooldown the player is waiting on, as "name: seconds left", longest first.
    public static List<String> active(Player p) {
        List<Map.Entry<String, Long>> waiting = new ArrayList<>();
        synchronized (ALL) {
            for (Cooldown each : ALL) {
                long left = each.remaining(p);
                if (left > 0) waiting.add(Map.entry(each.name, left));
            }
        }
        waiting.sort(Map.Entry.<String, Long>comparingByValue().reversed());
        List<String> lines = new ArrayList<>();
        for (var entry : waiting) lines.add(entry.getKey() + ": " + (entry.getValue() + 999) / 1000 + "s");
        return lines;
    }

    /// Makes every cooldown ready again for this player. How many were running.
    public static int clearAll(Player p) {
        int cleared = 0;
        synchronized (ALL) {
            for (Cooldown each : ALL) {
                if (each.remaining(p) > 0) cleared++;
                each.reset(p);
            }
        }
        return cleared;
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
