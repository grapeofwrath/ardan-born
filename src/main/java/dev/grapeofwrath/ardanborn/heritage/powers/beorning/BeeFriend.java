package dev.grapeofwrath.ardanborn.heritage.powers.beorning;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Material;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;

/** Beorning: Beorn kept bees, and his honey was famed. */
public final class BeeFriend extends BasePower {
    private static final double HONEY_HEAL = 4.0; // 2 hearts

    public BeeFriend() {
        super("bee_friend", "Bee-friend",
                "The bees of Beorn knew their keeper. They take no anger when you gather their honey or their comb, with smoke or without; and honey heals you 2 hearts.");
    }

    @Override
    public void hooks(Hooks hooks) {
        // Bees are angered at whoever takes from the hive; only a blow of yours turns them on you.
        hooks.onActive(EntityTargetLivingEntityEvent.class, e -> e.getTarget() instanceof Player p ? p : null, (_, e) -> {
            if (e.getEntity() instanceof Bee && e.getReason() != EntityTargetEvent.TargetReason.TARGET_ATTACKED_ENTITY) {
                e.setCancelled(true);
            }
        });
        hooks.onActive(PlayerItemConsumeEvent.class, PlayerItemConsumeEvent::getPlayer, (p, e) -> {
            if (e.getItem().getType() == Material.HONEY_BOTTLE) Effects.heal(p, HONEY_HEAL);
        });
    }
}
