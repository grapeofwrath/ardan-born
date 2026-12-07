package dev.grapeofwrath.ardanborn.weapons;

import dev.grapeofwrath.ardanborn.armor.effects.LoreWiseEffect;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// A race item used by right-clicking with it in the main hand, or in either hand where [#offHand] allows. It
/// doesn't stack, and whatever its base item does when used is stopped.
public abstract class Artifact extends RaceItem implements Listener {
    private final Cooldown cooldown = new Cooldown();
    /// The tick in which each player's last main-hand right-click was taken by something else.
    private final Map<UUID, Integer> mainHandUsed = new HashMap<>();

    protected Artifact(String id, String name, Template template, String people, Material base) {
        super(id, name, template, people, List.of(base));
    }

    protected abstract long cooldownMs(Player player);

    /// Whether it can be used right now. Tell the player if not.
    protected boolean ready(Player player) {
        return true;
    }

    protected abstract void use(Player player);

    /// Whether it also works from the off-hand.
    protected boolean offHand() {
        return false;
    }

    @Override
    public ItemStack upgrade(ItemStack base) {
        ItemStack item = super.upgrade(base);
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        return item;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!is(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!ItemPower.enabled(id)) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND && !fromOffHand(player)) return;
        if (!ready(player)) return;
        if (cooldown.tryUse(player, LoreWiseEffect.shorten(player, cooldownMs(player)))) use(player);
    }

    /// A right-click sends the main hand's use and then the off-hand's. The off-hand's counts only when the
    /// main hand holds nothing that took the click, and isn't this artifact too (which was used already).
    private boolean fromOffHand(Player player) {
        return offHand() && !is(player.getInventory().getItemInMainHand())
                && mainHandUsed.getOrDefault(player.getUniqueId(), -1) != Bukkit.getCurrentTick();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMainHandUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.useItemInHand() != Event.Result.DENY) return;
        mainHandUsed.put(event.getPlayer().getUniqueId(), Bukkit.getCurrentTick());
    }

    @EventHandler
    public void forgetMainHand(PlayerQuitEvent event) {
        mainHandUsed.remove(event.getPlayer().getUniqueId());
    }

    /// A lead would be tied to the animal.
    @EventHandler(priority = EventPriority.LOW)
    public void onUseOnEntity(PlayerInteractEntityEvent event) {
        if (is(event.getPlayer().getInventory().getItem(event.getHand()))) event.setCancelled(true);
    }
}
