package dev.grapeofwrath.ardanborn.heritage.powers.beorning;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/// Beorning: the slain lend you their strength.
///
/// Each kill adds a quarter of the creature's health to yours, as extra hearts that wear away as you are hurt.
public final class SpoilsOfVictory extends BasePower {
    private static final NamespacedKey MODIFIER = Keys.key("spoils_of_victory");
    private static final double MAX_BONUS = 60.0; // 30 hearts
    private static final double SHARE = 0.25;
    private final Map<UUID, Double> bonus = new HashMap<>();

    public SpoilsOfVictory() {
        super("spoils_of_victory", "Spoils of Victory",
                "The strength of what you slay passes into you. Each kill gives you hearts more, as many as a quarter of the creature's health, up to 30; and they wear away as you are hurt.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDeathEvent.class, e -> e.getEntity().getKiller(), (p, e) -> {
            double gained = Effects.maxHealth(e.getEntity()) * SHARE;
            double before = bonus.getOrDefault(p.getUniqueId(), 0.0);
            double after = Math.min(MAX_BONUS, before + gained);
            set(p, after);
            Effects.heal(p, after - before);
        });
        hooks.on(EntityDamageEvent.class, EventPriority.MONITOR, true, Powers::self, (p, e) -> {
            double before = bonus.getOrDefault(p.getUniqueId(), 0.0);
            if (before > 0) set(p, Math.max(0, before - e.getFinalDamage()));
        });
        hooks.on(PlayerRespawnEvent.class, PlayerRespawnEvent::getPlayer, (p, _) -> set(p, 0));
    }

    @Override
    public void lose(Player player) {
        set(player, 0);
    }

    private void set(Player player, double amount) {
        if (amount <= 0) bonus.remove(player.getUniqueId());
        else bonus.put(player.getUniqueId(), amount);
        Effects.modifier(player, Attribute.MAX_HEALTH, MODIFIER, amount, AttributeModifier.Operation.ADD_NUMBER);
        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        if (max != null && player.getHealth() > max.getValue()) player.setHealth(max.getValue());
    }
}
