package dev.grapeofwrath.ardanborn.items;

import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/// ArdanBorn's own buffs, which stack: while two or more sources give the same buff, it is one level higher,
/// though never above II by stacking. A source that is renewed counts once. Vanilla potions are left alone.
public final class Buffs {
    /// Amplifier 1 is level II.
    private static final int MOST_BY_STACKING = 1;

    private record Grant(int amplifier, int until) {}

    private static final Map<UUID, Map<PotionEffectType, Map<String, Grant>>> GRANTS = new HashMap<>();

    private Buffs() {}

    /// Gives a buff from a source, for `ticks`, at `amplifier` (0 is level I), raised by one while another
    /// source gives the same buff.
    public static void grant(LivingEntity target, PotionEffectType type, int ticks, int amplifier, String source,
                             boolean particles) {
        int now = Bukkit.getCurrentTick();
        Map<String, Grant> sources = GRANTS.computeIfAbsent(target.getUniqueId(), id -> new HashMap<>())
                .computeIfAbsent(type, t -> new HashMap<>());
        sources.values().removeIf(grant -> grant.until() <= now);
        sources.put(source, new Grant(amplifier, now + ticks));
        if (sources.size() == 1) {
            target.addPotionEffect(new PotionEffect(type, ticks, amplifier, true, particles, true));
            return;
        }
        // The longest source at its own level first, then the stacked level for as long as two sources last.
        // Vanilla keeps the longer, lower effect hidden beneath the higher one, and brings it back after.
        Grant longest = null;
        int second = now;
        int highest = 0;
        for (Grant grant : sources.values()) {
            highest = Math.max(highest, grant.amplifier());
            if (longest == null || grant.until() > longest.until()) {
                if (longest != null) second = Math.max(second, longest.until());
                longest = grant;
            } else {
                second = Math.max(second, grant.until());
            }
        }
        int level = Math.max(highest, Math.min(highest + 1, MOST_BY_STACKING));
        target.addPotionEffect(new PotionEffect(type, longest.until() - now, longest.amplifier(), true, particles, true));
        if (second > now && level > longest.amplifier()) {
            target.addPotionEffect(new PotionEffect(type, second - now, level, true, particles, true));
        }
    }

    /** Forgets a player's sources, when they leave. */
    public static void forget(UUID id) {
        GRANTS.remove(id);
    }
}
