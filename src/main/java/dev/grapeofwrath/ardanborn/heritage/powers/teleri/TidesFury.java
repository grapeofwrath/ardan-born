package dev.grapeofwrath.ardanborn.heritage.powers.teleri;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** Teleri: the wrath of the sea, as at the Kinslaying of Alqualondë. */
public final class TidesFury extends BasePower {
    public TidesFury() {
        super("tides_fury", "Tide's Fury",
                "The wrath of the sea is in your arm. While you stand in water or rain, your melee and trident hits deal 25% more damage.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDamageByEntityEvent.class, TidesFury::attacker, (p, e) -> {
            if (p.isInWaterOrRain()) e.setDamage(e.getDamage() * 1.25);
        });
    }

    private static Player attacker(EntityDamageByEntityEvent e) {
        Player melee = Powers.meleeBy(e);
        if (melee != null) return melee;
        return e.getDamager() instanceof Trident t && t.getShooter() instanceof Player p ? p : null;
    }
}
