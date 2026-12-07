package dev.grapeofwrath.ardanborn.heritage.powers.teleri;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;

/** Teleri: shipwrights of Alqualondë, at home with their hands in the sea. */
public final class ShipwrightsHands extends BasePower {
    private static final NamespacedKey MODIFIER = Keys.key("shipwrights_hands");
    private static final NamespacedKey AFLOAT = Keys.key("shipwrights_hands_afloat");
    /// Underwater mining is a fifth of the speed on land: five times it is the same.
    private static final double BONUS = 4.0;
    /// Off the ground, mining is a fifth again. Breath of the Sea keeps the Teleri afloat, so they are
    /// seldom on the ground beneath the water: there, five times again.
    private static final double AFLOAT_BONUS = 4.0;

    public ShipwrightsHands() {
        super("shipwrights_hands", "Shipwright's Hands",
                "The Teleri built their swan-ships with their hands in the sea. Beneath the water you dig as swiftly as on land, even as you float.");
    }

    @Override
    public void hooks(Hooks hooks) {
        // Checked as they move, so settling onto the sea floor or lifting off it changes the speed at once.
        hooks.onActive(PlayerMoveEvent.class, PlayerMoveEvent::getPlayer, (p, _) -> afloat(p));
    }

    @Override
    public void tick(Player player) {
        afloat(player);
    }

    @Override
    public void gain(Player player) {
        Effects.modifier(player, Attribute.SUBMERGED_MINING_SPEED, MODIFIER, BONUS, AttributeModifier.Operation.ADD_SCALAR);
    }

    @Override
    public void lose(Player player) {
        Effects.modifier(player, Attribute.SUBMERGED_MINING_SPEED, MODIFIER, 0, AttributeModifier.Operation.ADD_SCALAR);
        Effects.scale(player, Attribute.BLOCK_BREAK_SPEED, AFLOAT, 0);
    }

    /// Makes up for vanilla's off-the-ground penalty while the eyes are under water.
    private static void afloat(Player p) {
        boolean afloat = p.isUnderWater() && !p.isOnGround();
        Effects.scale(p, Attribute.BLOCK_BREAK_SPEED, AFLOAT, afloat ? AFLOAT_BONUS : 0);
    }
}
