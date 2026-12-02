package dev.grapeofwrath.ardanborn.heritage.powers.uruk_hai;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Uruk-hai: fury of battle. */
public final class BattleFury extends BasePower {
    private static final long FURY_MS = 8_000;
    /// When each player's fury last began, so items (the Scimitar of Isengard) can tell it's active.
    private static final Map<UUID, Long> furyFrom = new HashMap<>();

    public BattleFury() {
        super("battle_fury", "Battle-fury",
                "With each slaying a fury comes upon you, and you have Speed for 8 seconds and Strength for 5 seconds.");
    }

    /** Whether the player killed something with Battle-fury in the last 8 seconds. */
    public static boolean active(Player player) {
        Long from = furyFrom.get(player.getUniqueId());
        return from != null && System.currentTimeMillis() - from < FURY_MS;
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDeathEvent.class, e -> e.getEntity().getKiller(), (p, _) -> {
            Powers.effect(p, PotionEffectType.SPEED, 160, 0);
            Powers.effect(p, PotionEffectType.STRENGTH, 100, 0);
            furyFrom.put(p.getUniqueId(), System.currentTimeMillis());
        });
    }

    @Override
    public void lose(Player player) {
        furyFrom.remove(player.getUniqueId());
    }
}
