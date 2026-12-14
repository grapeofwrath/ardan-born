package dev.grapeofwrath.ardanborn.heritage.powers.ranger;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.ProjectileLaunchEvent;

/// Ranger: the full moon is the hunter's moon. On a full-moon night in the Overworld, [HuntPrey] marks for twice
/// as long and its prey takes 40% more, and the Ranger's arrows fly a quarter faster.
public final class HuntersMoon extends BasePower {
    public static final String ID = "hunters_moon";
    private static final double ARROW_SPEED = 1.25;

    public HuntersMoon() {
        super(ID, "Hunter's Moon",
                "The full moon is the hunter's moon. Beneath it your prey is marked for twice as long and takes 40% more harm from you, and your arrows fly a quarter faster.");
    }

    /// Whether the player has this power and the moon is full over their world tonight.
    public static boolean active(Player p) {
        return PlayerHeritage.has(p, ID) && Powers.isFullMoonNight(p.getWorld());
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(ProjectileLaunchEvent.class,
                e -> e.getEntity() instanceof AbstractArrow arrow && arrow.getShooter() instanceof Player p ? p : null,
                (p, e) -> {
                    if (!Powers.isFullMoonNight(p.getWorld())) return;
                    e.getEntity().setVelocity(e.getEntity().getVelocity().multiply(ARROW_SPEED));
                });
    }
}
