package dev.grapeofwrath.ardanborn.heritage.powers.silvan;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.potion.PotionEffectType;

/// Silvan Elves: the Wood-elves feasted in the glades of Mirkwood beneath the stars.
///
/// The food is eaten after the event, so its saturation is added a tick later, never above the food level.
public final class FeastOfStarlight extends BasePower {
    public static final String ID = "feast_of_starlight";
    private static final double RANGE = 8;
    private static final int REGENERATION_TICKS = 200;
    private static final float SATURATION = 2f;

    public FeastOfStarlight() {
        super(ID, "Feast of Starlight",
                "The Wood-elves loved the stars, and feasted beneath them in the glades of Mirkwood. When you eat at night under open sky your food gives 2 more saturation, and you and the players within 8 blocks gain Regeneration I for 10 seconds.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(PlayerItemConsumeEvent.class, PlayerItemConsumeEvent::getPlayer, (p, e) -> {
            if (!e.getItem().getType().isEdible() || !underTheStars(p)) return;
            p.getScheduler().run(Effects.plugin(), _ -> {
                p.setSaturation(Math.min(p.getFoodLevel(), p.getSaturation() + SATURATION));
                for (Player near : p.getLocation().getNearbyPlayers(RANGE)) {
                    Powers.effect(near, PotionEffectType.REGENERATION, REGENERATION_TICKS, 0);
                }
            }, null);
        });
    }

    /// Night in the Overworld with open sky overhead, as for the Peredhil's Star of Eärendil.
    private static boolean underTheStars(Player p) {
        return Powers.isNight(p.getWorld()) && p.getEyeLocation().getBlock().getLightFromSky() >= 15;
    }
}
