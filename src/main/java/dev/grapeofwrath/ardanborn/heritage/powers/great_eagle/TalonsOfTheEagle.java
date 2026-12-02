package dev.grapeofwrath.ardanborn.heritage.powers.great_eagle;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** Great Eagle: they stoop upon their foes from the sky. */
public final class TalonsOfTheEagle extends BasePower {
    public TalonsOfTheEagle() {
        super("talons_of_the_eagle", "Talons of the Eagle",
                "As the Eagles stooped upon the wolves and the goblins, so you strike from the air: while you glide your blows deal twice their damage.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageByEntityEvent.class, e -> e.getDamager() instanceof Player p ? p : null, (p, e) -> {
            if (p.isGliding()) e.setDamage(e.getDamage() * 2);
        });
    }
}
