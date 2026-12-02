package dev.grapeofwrath.ardanborn.heritage.powers.beorning;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/** Beorning: the strength of the bear is in them. */
public final class BearStrength extends BasePower {
    private static final NamespacedKey MODIFIER = Keys.key("bear_strength");
    private static final double BONUS = 20.0; // 10 hearts

    public BearStrength() {
        super("bear_strength", "Bear-strength",
                "Great and strong were the kin of Beorn, and hard to bring down: you have 10 hearts more, 20 in all.");
    }

    @Override
    public void gain(Player player) {
        Effects.modifier(player, Attribute.MAX_HEALTH, MODIFIER, BONUS, AttributeModifier.Operation.ADD_NUMBER);
    }

    @Override
    public void lose(Player player) {
        Effects.modifier(player, Attribute.MAX_HEALTH, MODIFIER, 0, AttributeModifier.Operation.ADD_NUMBER);
    }
}
