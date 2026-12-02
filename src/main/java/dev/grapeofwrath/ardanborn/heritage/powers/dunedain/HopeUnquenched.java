package dev.grapeofwrath.ardanborn.heritage.powers.dunedain;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Notices;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffectType;

/** Dúnedain: hope in the darkest hour. */
public final class HopeUnquenched extends BasePower {
    private static final Cooldown cooldown = Cooldown.forPower("Hope Unquenched");

    public HopeUnquenched() {
        super("hope_unquenched", "Hope Unquenched",
                "When a blow has left you below 30% of your health, a strength unlooked-for awakes, and you are granted Resistance and Regeneration for 8 seconds; but not again until 90 seconds are gone.");
    }

    /** Makes Hope Unquenched ready again (the Horn of Gondor, blown by one of the Dúnedain). */
    public static void renew(Player player) {
        cooldown.reset(player);
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDamageEvent.class, EventPriority.MONITOR, true, Powers::self, (p, e) -> {
            var attr = p.getAttribute(Attribute.MAX_HEALTH);
            double max = attr == null ? 20.0 : attr.getValue();
            double after = p.getHealth() - e.getFinalDamage();
            if (after <= 0 || after > max * 0.3) return;
            if (!cooldown.tryUseQuiet(p, 90_000)) return;
            Powers.effect(p, PotionEffectType.RESISTANCE, 160, 0);
            Powers.effect(p, PotionEffectType.REGENERATION, 160, 0);
            p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 20, 0.4, 0.6, 0.4, 0.02);
            Notices.actionBar(p, Component.text("This too shall pass!", NamedTextColor.GOLD));
        });
    }
}
