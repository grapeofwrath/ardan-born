package dev.grapeofwrath.ardanborn.heritage.powers.dunedain;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/** Dúnedain: tall were the Men of Westernesse. */
public final class LongReach extends BasePower {
    private static final NamespacedKey BLOCKS = Keys.key("long_reach_blocks");
    private static final NamespacedKey ENTITIES = Keys.key("long_reach_entities");
    private static final double BONUS = 1.5;

    public LongReach() {
        super("long_reach", "Long Reach",
                "Tall were the Men of Westernesse, and long of arm. You reach 1.5 blocks further, to blocks and to creatures alike.");
    }

    @Override
    public void gain(Player player) {
        Effects.modifier(player, Attribute.BLOCK_INTERACTION_RANGE, BLOCKS, BONUS, AttributeModifier.Operation.ADD_NUMBER);
        Effects.modifier(player, Attribute.ENTITY_INTERACTION_RANGE, ENTITIES, BONUS, AttributeModifier.Operation.ADD_NUMBER);
    }

    @Override
    public void lose(Player player) {
        Effects.modifier(player, Attribute.BLOCK_INTERACTION_RANGE, BLOCKS, 0, AttributeModifier.Operation.ADD_NUMBER);
        Effects.modifier(player, Attribute.ENTITY_INTERACTION_RANGE, ENTITIES, 0, AttributeModifier.Operation.ADD_NUMBER);
    }
}
