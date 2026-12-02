package dev.grapeofwrath.ardanborn.heritage.powers.peredhil;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/** Peredhil: the swiftness of the Elves is in them. */
public final class SwiftOfTheHalfElven extends BasePower {
    private static final NamespacedKey MODIFIER = Keys.key("swift_of_the_half_elven");
    private static final double BONUS = 0.2;

    public SwiftOfTheHalfElven() {
        super("swift_of_the_half_elven", "Swift of the Half-elven",
                "Something of the swiftness of the Eldar is in you, and you go 20% faster afoot.");
    }

    @Override
    public void gain(Player player) {
        Effects.modifier(player, Attribute.MOVEMENT_SPEED, MODIFIER, BONUS, AttributeModifier.Operation.ADD_SCALAR);
    }

    @Override
    public void lose(Player player) {
        Effects.modifier(player, Attribute.MOVEMENT_SPEED, MODIFIER, 0, AttributeModifier.Operation.ADD_SCALAR);
    }
}
