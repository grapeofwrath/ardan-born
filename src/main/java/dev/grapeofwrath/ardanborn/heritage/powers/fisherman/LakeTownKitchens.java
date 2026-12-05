package dev.grapeofwrath.ardanborn.heritage.powers.fisherman;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.items.lore.FishAndChips;
import dev.grapeofwrath.ardanborn.items.lore.SmokedSalmon;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.Recipe;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/// Fisherman: the dishes of Lake-town, which only a Fisherman can make. The recipes are anyone's to see;
/// for anyone else the grid gives nothing, and a crafter never makes them.
public final class LakeTownKitchens extends BasePower {
    public static final String ID = "lake_town_kitchens";
    private static final Set<NamespacedKey> DISHES = Set.of(FishAndChips.RECIPE, SmokedSalmon.RECIPE);

    public LakeTownKitchens() {
        super(ID, "Lake-town Kitchens",
                "In Esgaroth fish was on every table, and you know its kitchens. You alone may make Fish and Chips and Smoked Salmon, which fill you better than any fish plainly cooked.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.always(PrepareItemCraftEvent.class, EventPriority.HIGH, false, e -> {
            if (!isDish(e.getRecipe())) return;
            if (!(e.getView().getPlayer() instanceof Player p) || !PlayerHeritage.has(p, ID)) {
                e.getInventory().setResult(null);
            }
        });
        hooks.always(CrafterCraftEvent.class, EventPriority.HIGH, true, e -> {
            if (isDish(e.getRecipe())) e.setCancelled(true);
        });
    }

    private static boolean isDish(@Nullable Recipe recipe) {
        return recipe instanceof Keyed keyed && DISHES.contains(keyed.getKey());
    }
}
