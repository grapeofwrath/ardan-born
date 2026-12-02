package dev.grapeofwrath.ardanborn.heritage.powers.hobbit;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.PlayerData;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/// Hobbit: "What has it got in its pocketses?"
///
/// Nine slots kept apart from the inventory, in the plugin's player data, so nothing in them drops on death.
public final class BagginsPocket extends BasePower {
    public static final String ID = "baggins_pocket";
    private static final int SIZE = 9;
    /// The chestplate slot of the player's own inventory screen.
    private static final int CHEST_SLOT = 38;

    public BagginsPocket() {
        super(ID, "Baggins' Pocket",
                "Hobbits have ever kept more in their pockets than any would guess. You have 9 slots more, which are not lost when you die. Right-click your chestplate slot, or say /pocket, to open them.");
    }

    /// The open pocket screen, so its contents are saved when it closes.
    private static final class Pocket implements InventoryHolder {
        final UUID owner;
        Inventory inventory;

        Pocket(UUID owner) {
            this.owner = owner;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    /** Opens the pocket, if the player has the power. Returns whether it opened. */
    public static boolean open(Player player) {
        if (!PlayerHeritage.has(player, ID)) return false;
        Pocket pocket = new Pocket(player.getUniqueId());
        pocket.inventory = Bukkit.createInventory(pocket, SIZE, Component.text("Baggins' Pocket"));
        pocket.inventory.setContents(PlayerData.pocket(player.getUniqueId(), SIZE));
        player.openInventory(pocket.inventory);
        player.playSound(player.getLocation(), Sound.ITEM_BUNDLE_INSERT, 0.6f, 1.1f);
        return true;
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(InventoryClickEvent.class, e -> e.getWhoClicked() instanceof Player p ? p : null, (p, e) -> {
            if (e.getClick() != ClickType.RIGHT || e.getClickedInventory() == null
                    || e.getClickedInventory().getType() != InventoryType.PLAYER || e.getSlot() != CHEST_SLOT) return;
            if (!e.getCursor().isEmpty()) return;
            e.setCancelled(true);
            // Opening a screen from inside a click event is unsafe; wait a tick.
            p.getScheduler().run(dev.grapeofwrath.ardanborn.items.Effects.plugin(), _ -> open(p), null);
        });
        hooks.always(InventoryCloseEvent.class, e -> {
            if (e.getInventory().getHolder(false) instanceof Pocket pocket) {
                PlayerData.setPocket(pocket.owner, e.getInventory().getContents());
            }
        });
    }

    /// When a Hobbit is no longer a Hobbit, what was in the pocket is given back, and any that won't fit is
    /// dropped at their feet.
    @Override
    public void forsake(Player player) {
        if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof Pocket) player.closeInventory();
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack item : PlayerData.pocket(player.getUniqueId(), SIZE)) {
            if (item != null && !item.isEmpty()) items.add(item);
        }
        if (items.isEmpty()) return;
        PlayerData.setPocket(player.getUniqueId(), new ItemStack[SIZE]);
        player.give(items);
    }
}
