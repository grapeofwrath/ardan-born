package dev.grapeofwrath.ardanborn.heritage.powers.apothecary;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.items.lore.Miruvor;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.Keyed;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.Recipe;
import org.jetbrains.annotations.Nullable;

/// Apothecary: the cordial of Imladris, which only an Apothecary can make. The recipe is anyone's to see;
/// for anyone else the grid gives nothing, and a crafter never makes it.
public final class CordialOfImladris extends BasePower {
    public static final String ID = "cordial_of_imladris";

    public CordialOfImladris() {
        super(ID, "Cordial of Imladris",
                "The making of the cordial of Imladris was taught to few, and you are among them. You alone may make Miruvor.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.always(PrepareItemCraftEvent.class, EventPriority.HIGH, false, e -> {
            if (!isMiruvor(e.getRecipe())) return;
            if (!(e.getView().getPlayer() instanceof Player p) || !PlayerHeritage.has(p, ID)) {
                e.getInventory().setResult(null);
            }
        });
        hooks.always(CrafterCraftEvent.class, EventPriority.HIGH, true, e -> {
            if (isMiruvor(e.getRecipe())) e.setCancelled(true);
        });
    }

    private static boolean isMiruvor(@Nullable Recipe recipe) {
        return recipe instanceof Keyed keyed && Miruvor.RECIPE.equals(keyed.getKey());
    }
}
