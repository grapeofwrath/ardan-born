package dev.grapeofwrath.ardanborn.heritage.powers.silvan;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffectType;

/** Silvan Elves: runners of the treetops. */
public final class LeafWalker extends BasePower {
    public LeafWalker() {
        super("leaf_walker", "Leaf-walker",
                "Upon the treetops the Silvan Elves run as upon a road. To land upon leaves does you no hurt, however far the fall, and while you stand on them you have Speed and Jump Boost.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageEvent.class, Powers::self, (p, e) -> {
            if (e.getCause() == EntityDamageEvent.DamageCause.FALL && onLeaves(p)) e.setCancelled(true);
        });
    }

    @Override
    public void tick(Player p) {
        if (!onLeaves(p)) return;
        Powers.effect(p, PotionEffectType.SPEED, 40, 1);
        Powers.effect(p, PotionEffectType.JUMP_BOOST, 40, 1);
    }

    private static boolean onLeaves(Player p) {
        return Tag.LEAVES.isTagged(p.getLocation().subtract(0, 0.1, 0).getBlock().getType());
    }
}
