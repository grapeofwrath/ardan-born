package dev.grapeofwrath.ardanborn.heritage.powers.defender;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** Defender: they stand in the line, and arrows rattle off them. */
public final class ShieldOfTheLine extends BasePower {
    public ShieldOfTheLine() {
        super("shield_of_the_line", "Shield of the Line",
                "You have stood in the line of battle, and learned to turn the arrows. Projectiles deal you but half their damage.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageByEntityEvent.class, Powers::self, (_, e) -> {
            if (e.getDamager() instanceof Projectile) e.setDamage(e.getDamage() * 0.5);
        });
    }
}
