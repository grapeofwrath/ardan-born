package dev.grapeofwrath.ardanborn.heritage.powers.burglar;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.potion.PotionEffectType;

/** Burglar. */
public final class QuietSteps extends BasePower {
    public QuietSteps() {
        super("quiet_steps", "Quiet Steps",
                "Even when you sneak there is some haste in your feet, and you go a little faster.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerToggleSneakEvent.class, PlayerToggleSneakEvent::getPlayer, (p, e) -> {
            if (e.isSneaking()) Powers.effect(p, PotionEffectType.SPEED, 40, 0);
        });
    }

    @Override
    public void tick(Player p) {
        if (p.isSneaking()) Powers.effect(p, PotionEffectType.SPEED, 40, 0);
    }
}
