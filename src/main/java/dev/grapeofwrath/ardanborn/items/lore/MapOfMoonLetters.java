package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Notices;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.LodestoneTracker;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.generator.structure.Structure;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.StructureSearchResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/// A map written with moon-letters, as Thrór's map was, bound to a compass. By night under the open sky it
/// reads them and points the way to the nearest village; under a full moon, sneaking, to deeper places.
public final class MapOfMoonLetters extends LoreItem {
    public static final String ID = "map_of_moon_letters";
    private static final long COOLDOWN_MS = 300_000;
    /// How far to look, in chunks, as `/locate` does.
    private static final int RADIUS = 100;
    private static final List<Structure> DEEP = List.of(Structure.TRIAL_CHAMBERS, Structure.ANCIENT_CITY);
    private static final String[] DIRECTIONS = {"south", "south-west", "west", "north-west", "north",
            "north-east", "east", "south-east"};
    private final Cooldown cooldown = new Cooldown();

    public MapOfMoonLetters() {
        super(ID, "Map of Moon-letters", TextColor.color(0xB8C4E8), ItemRarity.UNCOMMON, Material.COMPASS, null, 1);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Moon-letters are rune-letters, but you cannot see them.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Right-click at night under the sky: the nearest village",
                "Full moon, sneak: trial chambers or an ancient city");
    }

    @Override
    protected void setUp(Plugin plugin) {
        NamespacedKey key = key("recipe");
        ShapelessRecipe recipe = new ShapelessRecipe(key, create());
        recipe.addIngredient(Material.COMPASS).addIngredient(Material.MAP)
                .addIngredient(Material.GLOW_INK_SAC).addIngredient(Material.AMETHYST_SHARD);
        addRecipe(recipe, key);
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (!Powers.isRightClick(event.getAction()) || !is(event.getItem())) return;
        // Also keeps a lodestone from binding it.
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !enabled()) return;
        World world = player.getWorld();
        if (!Powers.isNight(world)) {
            say(player, "The letters cannot be read by the light of the sun.");
            return;
        }
        if (!underSky(player)) {
            say(player, "Only under the moon and stars can the letters be read.");
            return;
        }
        boolean deep = player.isSneaking();
        if (deep && Powers.moonPhase(world) != 0) {
            say(player, "Only under the full moon do the letters tell of deeper things.");
            return;
        }
        if (!cooldown.tryUse(player, COOLDOWN_MS)) return;
        Location from = player.getLocation();
        StructureSearchResult deepFound = deep ? nearestDeep(world, from) : null;
        Location found = deep ? (deepFound == null ? null : deepFound.getLocation()) : nearestVillage(world, from);
        if (found == null) {
            say(player, deep ? "The letters tell of no deep place near." : "The letters tell of no village near.");
            return;
        }
        ItemStack map = player.getInventory().getItemInMainHand();
        map.setData(DataComponentTypes.LODESTONE_TRACKER, LodestoneTracker.lodestoneTracker(found, false));
        player.getInventory().setItemInMainHand(map);
        player.playSound(from, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 1.2f);
        String what = deepFound == null ? "a village"
                : deepFound.getStructure().equals(Structure.ANCIENT_CITY) ? "an ancient city" : "trial chambers";
        int blocks = (int) Math.round(Math.hypot(found.getX() - from.getX(), found.getZ() - from.getZ()));
        say(player, "The letters shine: " + what + ", some " + blocks + " blocks to the " + direction(from, found) + ".");
    }

    @SuppressWarnings("deprecation") // The old structure type is the one search that covers every kind of village.
    private static @Nullable Location nearestVillage(World world, Location from) {
        return world.locateNearestStructure(from, org.bukkit.StructureType.VILLAGE, RADIUS, false);
    }

    private static @Nullable StructureSearchResult nearestDeep(World world, Location from) {
        StructureSearchResult nearest = null;
        for (Structure structure : DEEP) {
            StructureSearchResult result = world.locateNearestStructure(from, structure, RADIUS, false);
            if (result == null) continue;
            if (nearest == null || result.getLocation().distanceSquared(from)
                    < nearest.getLocation().distanceSquared(from)) nearest = result;
        }
        return nearest;
    }

    private static boolean underSky(Player player) {
        Location eye = player.getEyeLocation();
        return player.getWorld().getHighestBlockYAt(eye, HeightMap.MOTION_BLOCKING_NO_LEAVES) < eye.getY();
    }

    private static String direction(Location from, Location to) {
        double angle = Math.toDegrees(Math.atan2(-(to.getX() - from.getX()), to.getZ() - from.getZ()));
        int index = (int) Math.round(((angle % 360) + 360) % 360 / 45) % 8;
        return DIRECTIONS[index];
    }

    private static void say(Player player, String message) {
        Notices.actionBar(player, Component.text(message, NamedTextColor.GRAY));
    }
}
