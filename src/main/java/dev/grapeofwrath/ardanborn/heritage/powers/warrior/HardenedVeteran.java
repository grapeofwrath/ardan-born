package dev.grapeofwrath.ardanborn.heritage.powers.warrior;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/** Warrior: years of battle have toughened you. */
public final class HardenedVeteran extends BasePower {
    private static final NamespacedKey HEALTH = Keys.key("hardened_veteran_health");
    private static final NamespacedKey KNOCKBACK = Keys.key("hardened_veteran_knockback");
    private static final double BONUS_HEALTH = 4.0; // 2 hearts
    private static final double BONUS_KNOCKBACK = 0.25;

    public HardenedVeteran() {
        super("hardened_veteran", "Hardened Veteran",
                "Many wars have you seen, and they have made you hard. You have 2 hearts more, and are not lightly knocked back.");
    }

    /// Transient modifiers: never saved with the player, so a crash can't leave them behind.
    @Override
    public void gain(Player player) {
        add(player.getAttribute(Attribute.MAX_HEALTH), HEALTH, BONUS_HEALTH);
        add(player.getAttribute(Attribute.KNOCKBACK_RESISTANCE), KNOCKBACK, BONUS_KNOCKBACK);
    }

    @Override
    public void lose(Player player) {
        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        if (health != null) health.removeModifier(HEALTH);
        AttributeInstance knockback = player.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
        if (knockback != null) knockback.removeModifier(KNOCKBACK);
    }

    private static void add(AttributeInstance attr, NamespacedKey key, double amount) {
        if (attr == null || attr.getModifier(key) != null) return;
        attr.addTransientModifier(new AttributeModifier(key, amount, AttributeModifier.Operation.ADD_NUMBER));
    }
}
