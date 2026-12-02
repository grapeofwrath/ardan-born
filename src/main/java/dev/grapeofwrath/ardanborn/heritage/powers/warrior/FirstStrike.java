package dev.grapeofwrath.ardanborn.heritage.powers.warrior;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Warrior. */
public final class FirstStrike extends BasePower {
    private final Map<UUID, Long> lastAttack = new HashMap<>();

    public FirstStrike() {
        super("first_strike", "First Strike",
                "When for 3 seconds you have struck no blow, the next deals 50% more damage.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDamageByEntityEvent.class, Powers::meleeBy, (p, e) -> {
            long now = System.currentTimeMillis();
            Long last = lastAttack.put(p.getUniqueId(), now);
            if (last == null || now - last >= 3000) e.setDamage(e.getDamage() * 1.5);
        });
    }

    @Override
    public void lose(Player player) {
        lastAttack.remove(player.getUniqueId());
    }
}
