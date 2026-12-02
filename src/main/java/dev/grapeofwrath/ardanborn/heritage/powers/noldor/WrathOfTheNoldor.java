package dev.grapeofwrath.ardanborn.heritage.powers.noldor;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** Noldor: the long war against Morgoth. */
public final class WrathOfTheNoldor extends BasePower {
    public WrathOfTheNoldor() {
        super("wrath_of_the_noldor", "Wrath of the Noldor",
                "Since the First Age the Noldor have made war upon Morgoth. To the undead and the creatures of the Nether your melee hits deal 25% more damage.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageByEntityEvent.class, Powers::meleeBy, (_, e) -> {
            EntityType type = e.getEntity().getType();
            if (Powers.UNDEAD.contains(type) || Powers.NETHER.contains(type)) e.setDamage(e.getDamage() * 1.25);
        });
    }
}
