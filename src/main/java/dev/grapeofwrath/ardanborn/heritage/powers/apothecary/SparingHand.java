package dev.grapeofwrath.ardanborn.heritage.powers.apothecary;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BrewingStand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.BrewerInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/// Apothecary: little is wasted in their brewing. A stand remembers the last player who loaded an ingredient
/// into it by hand; when it brews for an Apothecary who is online, the ingredient may be kept.
public final class SparingHand extends BasePower {
    public static final String ID = "sparing_hand";
    private static final double KEEP_CHANCE = 1.0 / 3;
    /// On the brewing stand: the UUID of the last player to close it with an ingredient in it.
    private static final NamespacedKey BREWER = Keys.key("brewer");

    public SparingHand() {
        super(ID, "Sparing Hand",
                "Nothing is wasted in your brewing. A stand that you have filled keeps its ingredient one time in three.");
    }

    @Override
    public void hooks(Hooks hooks) {
        // Anyone who loads a stand becomes its brewer, so an Apothecary's claim passes to whoever loads it next.
        hooks.always(InventoryCloseEvent.class, e -> {
            if (!(e.getInventory() instanceof BrewerInventory inventory)) return;
            if (!(e.getPlayer() instanceof Player p)) return;
            ItemStack ingredient = inventory.getIngredient();
            if (ingredient == null || ingredient.isEmpty()) return;
            BrewingStand stand = live(inventory);
            if (stand == null) return;
            stand.getPersistentDataContainer().set(BREWER, PersistentDataType.STRING, p.getUniqueId().toString());
        });
        hooks.always(BrewEvent.class, EventPriority.MONITOR, true, e -> {
            Player brewer = brewer(e.getBlock());
            if (brewer == null || !PlayerHeritage.has(brewer, ID)) return;
            ItemStack ingredient = e.getContents().getIngredient();
            if (ingredient == null || ingredient.isEmpty()) return;
            if (ThreadLocalRandom.current().nextDouble() >= KEEP_CHANCE) return;
            ItemStack kept = ingredient.asOne();
            Block block = e.getBlock();
            // The stand uses the ingredient up after this event, so it is put back a tick later.
            Bukkit.getRegionScheduler().runDelayed(Effects.plugin(), block.getLocation(), _ -> giveBack(block, kept), 1);
        });
    }

    private static void giveBack(Block block, ItemStack kept) {
        if (!(block.getState(false) instanceof BrewingStand stand)) return;
        BrewerInventory inventory = stand.getInventory();
        ItemStack slot = inventory.getIngredient();
        if (slot == null || slot.isEmpty()) {
            inventory.setIngredient(kept);
        } else if (slot.isSimilar(kept) && slot.getAmount() < slot.getMaxStackSize()) {
            slot.add(1);
            inventory.setIngredient(slot);
        }
        // Otherwise the slot holds something else (a hopper filled it, or a bottle was left): nothing is put back.
    }

    private static @Nullable BrewingStand live(BrewerInventory inventory) {
        BrewingStand holder = inventory.getHolder();
        if (holder == null) return null;
        return holder.getBlock().getState(false) instanceof BrewingStand stand ? stand : null;
    }

    /// The online player who last loaded this stand, or null.
    static @Nullable Player brewer(Block block) {
        if (!(block.getState(false) instanceof BrewingStand stand)) return null;
        String id = stand.getPersistentDataContainer().get(BREWER, PersistentDataType.STRING);
        if (id == null) return null;
        try {
            return Bukkit.getPlayer(UUID.fromString(id));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
