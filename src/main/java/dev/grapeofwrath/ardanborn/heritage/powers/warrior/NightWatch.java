package dev.grapeofwrath.ardanborn.heritage.powers.warrior;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.Player;

/// Warrior: the watch kept under the full moon. On a full-moon night in the Overworld, [FirstStrike] deals twice
/// the damage and [Cleave]'s stroke falls on the others with all its weight. Its work is done by those powers.
public final class NightWatch extends BasePower {
    public static final String ID = "night_watch";

    public NightWatch() {
        super(ID, "Night-watch",
                "Under the full moon the Warrior keeps the watch. Then your first blow against a foe deals twice the damage, and your cleaving stroke falls with all its weight on those beside it.");
    }

    /// Whether the player has this power and the moon is full over their world tonight.
    public static boolean active(Player p) {
        return PlayerHeritage.has(p, ID) && Powers.isFullMoonNight(p.getWorld());
    }
}
