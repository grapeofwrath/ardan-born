package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Notices;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.generator.structure.Structure;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.map.MapCursor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/// A note washed in from the sea, which only a Fisherman draws up (see Déagol's Luck). Unrolled, it is a map
/// to the nearest unexplored place of one of the kinds vanilla maps lead to, each as likely as the others.
public final class NoteInABottle extends LoreItem {
    public static final String ID = "note_in_a_bottle";
    /// In chunks, as a cartographer searches.
    private static final int RADIUS = 100;
    /// Kinds tried before giving up, so that a note opened where little is found doesn't stall the server.
    private static final int TRIES = 3;

    private record Kind(String name, Structure structure, MapCursor.Type cursor) {}

    private static final List<Kind> KINDS = List.of(
            new Kind("Buried Treasure Map", Structure.BURIED_TREASURE, MapCursor.Type.RED_X),
            new Kind("Ocean Explorer Map", Structure.MONUMENT, MapCursor.Type.MONUMENT),
            new Kind("Woodland Explorer Map", Structure.MANSION, MapCursor.Type.MANSION),
            new Kind("Trial Explorer Map", Structure.TRIAL_CHAMBERS, MapCursor.Type.TRIAL_CHAMBERS),
            new Kind("Swamp Explorer Map", Structure.SWAMP_HUT, MapCursor.Type.SWAMP_HUT),
            new Kind("Jungle Explorer Map", Structure.JUNGLE_PYRAMID, MapCursor.Type.JUNGLE_TEMPLE),
            new Kind("Plains Village Map", Structure.VILLAGE_PLAINS, MapCursor.Type.VILLAGE_PLAINS),
            new Kind("Desert Village Map", Structure.VILLAGE_DESERT, MapCursor.Type.VILLAGE_DESERT),
            new Kind("Savanna Village Map", Structure.VILLAGE_SAVANNA, MapCursor.Type.VILLAGE_SAVANNA),
            new Kind("Taiga Village Map", Structure.VILLAGE_TAIGA, MapCursor.Type.VILLAGE_TAIGA),
            new Kind("Snowy Village Map", Structure.VILLAGE_SNOWY, MapCursor.Type.VILLAGE_SNOWY));

    public NoteInABottle() {
        super(ID, "Note in a Bottle", TextColor.color(0xD9C9A3), ItemRarity.UNCOMMON, Material.PRISMARINE_CRYSTALS,
                Material.GLASS_BOTTLE, 16);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Cast upon the waves by a hand unknown.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Right-click: unroll it");
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (!Powers.isRightClick(event.getAction()) || !is(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !enabled()) return;
        ItemStack map = findMap(player);
        if (map == null) {
            Notices.actionBar(player, Component.text("The ink has run, and the note cannot yet be read.", NamedTextColor.GRAY));
            return;
        }
        if (player.getGameMode() != GameMode.CREATIVE) player.getInventory().getItemInMainHand().subtract();
        player.getInventory().addItem(map).values()
                .forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1f, 0.9f);
        Notices.actionBar(player, Component.text("The note is a map, drawn by a hand long gone.", NamedTextColor.AQUA));
    }

    /// A map to the nearest unexplored place of a kind chosen at random, trying others if none is near.
    /// Only the Overworld holds these places.
    private static @Nullable ItemStack findMap(Player player) {
        World world = player.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) return null;
        List<Kind> order = new ArrayList<>(KINDS);
        Collections.shuffle(order);
        for (Kind kind : order.subList(0, TRIES)) {
            ItemStack map;
            try {
                map = Bukkit.createExplorerMap(world, player.getLocation(), kind.structure(), kind.cursor(), RADIUS, true);
            } catch (IllegalArgumentException | IllegalStateException e) {
                continue; // none within reach
            }
            if (map == null || map.isEmpty()) continue;
            map.setData(DataComponentTypes.ITEM_NAME, Component.text(kind.name()));
            return map;
        }
        return null;
    }
}
