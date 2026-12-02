package dev.grapeofwrath.ardanborn.heritage.powers.teleri;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.concurrent.ThreadLocalRandom;

/** Teleri: the sea gives up its treasures. */
public final class PearlsOfAlqualonde extends BasePower {
    public PearlsOfAlqualonde() {
        super("pearls_of_alqualonde", "Pearls of Alqualondë",
                "To the Teleri the sea yields up its treasures. While you hold a fishing rod you have Luck, and with each catch there is a 25% chance that a second comes with it.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(PlayerFishEvent.class, PlayerFishEvent::getPlayer, (_, e) -> {
            if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
            if (!(e.getCaught() instanceof Item caught)) return;
            if (ThreadLocalRandom.current().nextDouble() >= 0.25) return;
            Item extra = caught.getWorld().dropItem(caught.getLocation(), caught.getItemStack().clone());
            extra.setVelocity(caught.getVelocity());
        });
    }

    @Override
    public void tick(Player p) {
        if (p.getInventory().getItemInMainHand().getType() == Material.FISHING_ROD
                || p.getInventory().getItemInOffHand().getType() == Material.FISHING_ROD) {
            Powers.effect(p, PotionEffectType.LUCK, 60, 0);
        }
    }
}
