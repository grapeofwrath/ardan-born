package dev.grapeofwrath.ardanborn.heritage.powers.teleri;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/** Teleri: shipwrights of Alqualondë, at home with their hands in the sea. */
public final class ShipwrightsHands extends BasePower {
    private static final NamespacedKey MODIFIER = Keys.key("shipwrights_hands");
    /// Underwater mining is a fifth of the speed on land: five times it is the same.
    private static final double BONUS = 4.0;

    public ShipwrightsHands() {
        super("shipwrights_hands", "Shipwright's Hands",
                "The Teleri built their swan-ships with their hands in the sea. Beneath the water you dig as swiftly as on land.");
    }

    @Override
    public void gain(Player player) {
        Effects.modifier(player, Attribute.SUBMERGED_MINING_SPEED, MODIFIER, BONUS, AttributeModifier.Operation.ADD_SCALAR);
    }

    @Override
    public void lose(Player player) {
        Effects.modifier(player, Attribute.SUBMERGED_MINING_SPEED, MODIFIER, 0, AttributeModifier.Operation.ADD_SCALAR);
    }
}
