package dev.grapeofwrath.ardanborn.heritage.powers.cleric;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.lore.HealingHerbs;
import dev.grapeofwrath.ardanborn.items.lore.LoreItems;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;

import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/// Cleric: under the full moon the green things answer them most. On a full-moon night in the Overworld, Green
/// Thumb reaches twice as far and works three times as fast, Bountiful Harvest gives twice as much, and grass,
/// ferns and flowers broken give Healing Herbs 15% of the time.
public final class MoonlitHarvest extends BasePower {
    public static final String ID = "moonlit_harvest";
    private static final double HERB_CHANCE = 0.15;
    private static final Set<Material> GRASSES = EnumSet.of(Material.SHORT_GRASS, Material.TALL_GRASS,
            Material.FERN, Material.LARGE_FERN);

    public MoonlitHarvest() {
        super(ID, "Moonlit Harvest",
                "Under the full moon the green things answer you most. Then your Green Thumb reaches twice as far and works three times as fast, ripe crops give twice as much, and from grass, ferns and flowers you may gather Healing Herbs.");
    }

    /// Whether the player has this power and the moon is full over their world tonight.
    public static boolean active(Player p) {
        return PlayerHeritage.has(p, ID) && Powers.isFullMoonNight(p.getWorld());
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(BlockBreakEvent.class, BlockBreakEvent::getPlayer, (p, e) -> {
            Material type = e.getBlock().getType();
            if (!GRASSES.contains(type) && !Tag.FLOWERS.isTagged(type)) return;
            if (p.getGameMode() == GameMode.CREATIVE || !Powers.isFullMoonNight(p.getWorld())) return;
            if (ThreadLocalRandom.current().nextDouble() >= HERB_CHANCE) return;
            var at = e.getBlock().getLocation().add(0.5, 0.3, 0.5);
            at.getWorld().dropItemNaturally(at, LoreItems.create(HealingHerbs.ID));
        });
    }
}
