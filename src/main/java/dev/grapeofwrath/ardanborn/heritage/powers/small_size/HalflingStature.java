package dev.grapeofwrath.ardanborn.heritage.powers.small_size;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/** Small Size: the stature of the Halflings. */
public final class HalflingStature extends BasePower {
    private static final NamespacedKey MODIFIER = Keys.key("halfling_stature");
    /// Half the usual size: 0.9 blocks tall, so a 1-block gap lets you through without stooping.
    private static final double SCALE = -0.5;

    public HalflingStature() {
        super("halfling_stature", "Halfling Stature",
                "Small of stature are you, as the Halflings of the Shire, and scarce a block in height: you pass through gaps one block high without stooping.");
    }

    @Override
    public void gain(Player player) {
        Effects.modifier(player, Attribute.SCALE, MODIFIER, SCALE, AttributeModifier.Operation.ADD_SCALAR);
    }

    @Override
    public void lose(Player player) {
        Effects.modifier(player, Attribute.SCALE, MODIFIER, 0, AttributeModifier.Operation.ADD_SCALAR);
    }
}
