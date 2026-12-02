package dev.grapeofwrath.ardanborn.heritage.powers.dunedain;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Dúnedain: the long stride of the Rangers. */
public final class RangersStride extends BasePower {
    private static final int TICKS = 30;

    public RangersStride() {
        super("rangers_stride", "Ranger's Stride",
                "Long is the stride of the Rangers when they run: while you sprint you have Jump Boost II.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerToggleSprintEvent.class, PlayerToggleSprintEvent::getPlayer, (p, e) -> {
            if (e.isSprinting()) give(p);
            else stopOwn(p);
        });
    }

    @Override
    public void tick(Player p) {
        if (p.isSprinting()) give(p);
    }

    @Override
    public void lose(Player player) {
        stopOwn(player);
    }

    private static void give(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, TICKS, 1, true, false, true));
    }

    private static void stopOwn(Player p) {
        PotionEffect current = p.getPotionEffect(PotionEffectType.JUMP_BOOST);
        if (current != null && current.isAmbient() && current.getAmplifier() == 1 && current.getDuration() <= TICKS) {
            p.removePotionEffect(PotionEffectType.JUMP_BOOST);
        }
    }
}
