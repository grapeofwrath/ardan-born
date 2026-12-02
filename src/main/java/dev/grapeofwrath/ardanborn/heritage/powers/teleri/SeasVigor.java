package dev.grapeofwrath.ardanborn.heritage.powers.teleri;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/** Teleri: the sea strengthens its children. */
public final class SeasVigor extends BasePower {
    private static final NamespacedKey MODIFIER = Keys.key("seas_vigor");
    private static final double BONUS = 4.0; // 2 hearts

    public SeasVigor() {
        super("seas_vigor", "Sea's Vigor",
                "The sea gives strength to its children. While you stand in water or rain you have 2 hearts more.");
    }

    /// The modifier is transient: it is never saved with the player.
    @Override
    public void tick(Player player) {
        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        if (health == null) return;
        boolean wanted = player.isInWaterOrRain();
        boolean present = health.getModifier(MODIFIER) != null;
        if (wanted && !present) {
            health.addTransientModifier(new AttributeModifier(MODIFIER, BONUS, AttributeModifier.Operation.ADD_NUMBER));
        } else if (!wanted && present) {
            health.removeModifier(MODIFIER);
        }
    }

    @Override
    public void lose(Player player) {
        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        if (health != null) health.removeModifier(MODIFIER);
    }
}
