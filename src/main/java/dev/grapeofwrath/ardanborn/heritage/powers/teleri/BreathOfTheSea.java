package dev.grapeofwrath.ardanborn.heritage.powers.teleri;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityAirChangeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Teleri: breath of the sea, and sight and ease within it. */
public final class BreathOfTheSea extends BasePower {
    private static final NamespacedKey WEIGHTLESS = Keys.key("breath_of_the_sea_float");
    /// Long enough that the screen never flickers as it runs low.
    private static final int SIGHT_TICKS = 320;

    public BreathOfTheSea() {
        super("breath_of_the_sea", "Breath of the Sea",
                "The Teleri were born beside the shore, and water is to you as air: you may breathe beneath it without end, and see clearly in the deep, and rest there without sinking, rising when you leap and going down when you sneak.");
    }

    /// Air never runs down, so the bubbles never even start to drop.
    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityAirChangeEvent.class, Powers::self, (p, e) -> {
            if (e.getAmount() < p.getRemainingAir()) e.setCancelled(true);
        });
        // Weightless only while the eyes are under: checked as they move, so leaping out of the water isn't a
        // flight upward until the next second.
        hooks.onActive(PlayerMoveEvent.class, PlayerMoveEvent::getPlayer, (p, _) -> setWeightless(p, p.isUnderWater()));
    }

    /// With eyes beneath the water: Night Vision, and no gravity, so the player hangs still until they jump
    /// or sneak. Gravity is an attribute, so the client moves smoothly with it.
    @Override
    public void tick(Player p) {
        boolean under = p.isUnderWater();
        if (under) {
            Powers.effect(p, PotionEffectType.NIGHT_VISION, SIGHT_TICKS, 0);
        } else {
            stopSight(p);
        }
        setWeightless(p, under);
    }

    @Override
    public void lose(Player p) {
        stopSight(p);
        setWeightless(p, false);
    }

    private static void setWeightless(Player p, boolean wanted) {
        AttributeInstance gravity = p.getAttribute(Attribute.GRAVITY);
        if (gravity == null) return;
        boolean present = gravity.getModifier(WEIGHTLESS) != null;
        if (wanted && !present) {
            gravity.addTransientModifier(new AttributeModifier(WEIGHTLESS, -1,
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        } else if (!wanted && present) {
            gravity.removeModifier(WEIGHTLESS);
        }
    }

    /// Takes off only our own Night Vision (ambient, no longer than ours), never a potion's.
    private static void stopSight(Player p) {
        PotionEffect current = p.getPotionEffect(PotionEffectType.NIGHT_VISION);
        if (current != null && current.isAmbient() && current.getDuration() <= SIGHT_TICKS) {
            p.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
    }
}
