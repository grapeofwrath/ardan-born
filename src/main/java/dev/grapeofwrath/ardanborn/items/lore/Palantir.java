package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.Notices;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.generator.structure.Structure;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.StructureSearchResult;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/// A seeing-stone. Right-click, choose a kind of place, and the stone shows the way to the nearest one: a
/// trail of light for a while, and how far it lies and in what direction. Then it is dark for 10 minutes.
public final class Palantir extends LoreItem {
    private static final long COOLDOWN_MS = 600_000;
    /// How far the stone looks, in chunks.
    private static final int SEARCH_CHUNKS = 64;
    private static final int SHOW_SECONDS = 15;
    private static final double CHEST_CHANCE = 0.10;
    private static final Particle.DustOptions GLOW = new Particle.DustOptions(Color.fromRGB(0xF0A040), 1.2f);
    private final Cooldown cooldown = new Cooldown();

    /// A kind of place the stone can seek, with the structures that count as it.
    private record Sight(String name, Material icon, World.Environment world, List<Structure> structures) {}

    private static final List<Sight> SIGHTS = List.of(
            new Sight("Village", Material.BELL, World.Environment.NORMAL, List.of(Structure.VILLAGE_PLAINS,
                    Structure.VILLAGE_DESERT, Structure.VILLAGE_SAVANNA, Structure.VILLAGE_SNOWY, Structure.VILLAGE_TAIGA)),
            new Sight("Pillager Outpost", Material.CROSSBOW, World.Environment.NORMAL, List.of(Structure.PILLAGER_OUTPOST)),
            new Sight("Woodland Mansion", Material.DARK_OAK_LOG, World.Environment.NORMAL, List.of(Structure.MANSION)),
            new Sight("Desert Pyramid", Material.SANDSTONE, World.Environment.NORMAL, List.of(Structure.DESERT_PYRAMID)),
            new Sight("Jungle Temple", Material.MOSSY_COBBLESTONE, World.Environment.NORMAL, List.of(Structure.JUNGLE_PYRAMID)),
            new Sight("Swamp Hut", Material.CAULDRON, World.Environment.NORMAL, List.of(Structure.SWAMP_HUT)),
            new Sight("Igloo", Material.SNOW_BLOCK, World.Environment.NORMAL, List.of(Structure.IGLOO)),
            new Sight("Ocean Monument", Material.PRISMARINE, World.Environment.NORMAL, List.of(Structure.MONUMENT)),
            new Sight("Trail Ruins", Material.BRUSH, World.Environment.NORMAL, List.of(Structure.TRAIL_RUINS)),
            new Sight("Trial Chambers", Material.TRIAL_KEY, World.Environment.NORMAL, List.of(Structure.TRIAL_CHAMBERS)),
            new Sight("Stronghold", Material.ENDER_EYE, World.Environment.NORMAL, List.of(Structure.STRONGHOLD)),
            new Sight("Ancient City", Material.SCULK, World.Environment.NORMAL, List.of(Structure.ANCIENT_CITY)),
            new Sight("Nether Fortress", Material.NETHER_BRICKS, World.Environment.NETHER, List.of(Structure.FORTRESS)),
            new Sight("Bastion Remnant", Material.GILDED_BLACKSTONE, World.Environment.NETHER, List.of(Structure.BASTION_REMNANT)),
            new Sight("End City", Material.PURPUR_BLOCK, World.Environment.THE_END, List.of(Structure.END_CITY)));

    /// The choosing screen. Each slot holds the sight at the same index of [#sights].
    private static final class Menu implements InventoryHolder {
        private final List<Sight> sights;
        private Inventory inventory;

        Menu(List<Sight> sights) {
            this.sights = sights;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    public Palantir() {
        super("palantir", "Palantír", TextColor.color(0xF0A040), ItemRarity.EPIC, Material.PRISMARINE_CRYSTALS,
                Material.ENDER_EYE, 1);
    }

    @Override
    protected List<String> flavor() {
        return List.of("A seeing-stone of Númenor.", "Far it sees, but not all it shows is good.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Right-click: choose a place, and", "the stone shows the way to it");
    }

    @Override
    protected void setUp(Plugin plugin) {
        LoreLoot.chest(LoreLoot.tables("chests/ancient_city"), this::create, CHEST_CHANCE);
        LoreLoot.chest(LoreLoot.tables("chests/stronghold"), this::create, CHEST_CHANCE);
        // The stones of the North were lost with Arvedui in the Ice Bay of Forochel.
        LoreLoot.chest(LoreLoot.table("chests/igloo_chest"), this::create, CHEST_CHANCE);
        LoreLoot.chest(LoreLoot.table("chests/shipwreck_treasure"), this::create, CHEST_CHANCE);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!is(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !enabled()) return;
        long dark = cooldown.remaining(player);
        if (dark > 0) {
            Notices.actionBar(player, Component.text("The stone is dark. Ready in " + (dark + 999) / 1000 + "s",
                    NamedTextColor.GRAY));
            return;
        }
        List<Sight> here = new ArrayList<>();
        for (Sight sight : SIGHTS) {
            if (sight.world() == player.getWorld().getEnvironment()) here.add(sight);
        }
        if (here.isEmpty()) {
            Notices.actionBar(player, Component.text("The stone shows nothing here.", NamedTextColor.GRAY));
            return;
        }
        Menu menu = new Menu(here);
        Inventory inventory = Bukkit.createInventory(menu, 18, Component.text("What would you see?"));
        menu.inventory = inventory;
        for (int i = 0; i < here.size(); i++) {
            ItemStack icon = ItemStack.of(here.get(i).icon());
            icon.setData(DataComponentTypes.ITEM_NAME, Component.text(here.get(i).name(), NamedTextColor.GOLD));
            icon.setData(DataComponentTypes.TOOLTIP_DISPLAY,
                    io.papermc.paper.datacomponent.item.TooltipDisplay.tooltipDisplay().build());
            inventory.setItem(i, icon);
        }
        player.openInventory(inventory);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 0.6f);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof Menu) event.setCancelled(true);
    }

    @EventHandler
    public void onChoose(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof Menu menu)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getInventory()) return;
        int slot = event.getSlot();
        if (slot < 0 || slot >= menu.sights.size()) return;
        Sight sight = menu.sights.get(slot);
        player.getScheduler().run(Effects.plugin(), _ -> {
            player.closeInventory();
            seek(player, sight);
        }, null);
    }

    private void seek(Player player, Sight sight) {
        Location from = player.getLocation();
        Location found = nearest(from, sight);
        if (found == null) {
            Notices.actionBar(player, Component.text("The stone shows no " + sight.name().toLowerCase()
                    + " within its sight.", NamedTextColor.GRAY));
            return;
        }
        if (!cooldown.tryUse(player, COOLDOWN_MS)) return;
        player.playSound(from, Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.4f);
        int distance = (int) Math.round(Math.hypot(found.getX() - from.getX(), found.getZ() - from.getZ()));
        Component told = Component.text("The stone shows a " + sight.name().toLowerCase() + ", " + distance
                + " blocks to the " + direction(from, found) + ".", NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, true);
        player.sendMessage(told);
        for (int tick = 0; tick < SHOW_SECONDS * 20; tick += 10) {
            player.getScheduler().runDelayed(Effects.plugin(), _ -> trail(player, found), null, 1L + tick);
        }
    }

    private static @Nullable Location nearest(Location from, Sight sight) {
        Location best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Structure structure : sight.structures()) {
            StructureSearchResult result = from.getWorld().locateNearestStructure(from, structure, SEARCH_CHUNKS, false);
            if (result == null) continue;
            double distance = result.getLocation().distanceSquared(from);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = result.getLocation();
            }
        }
        return best;
    }

    /// A line of light from the player toward the place, which only they see.
    private static void trail(Player player, Location target) {
        if (!player.isOnline() || player.getWorld() != target.getWorld()) return;
        Location eye = player.getEyeLocation();
        Vector way = target.toVector().setY(eye.getY()).subtract(eye.toVector());
        if (way.lengthSquared() < 1) return;
        way.normalize();
        for (double d = 1.5; d <= 9; d += 0.75) {
            player.spawnParticle(Particle.DUST, eye.clone().add(way.clone().multiply(d)).subtract(0, 0.4, 0), 1, 0, 0, 0, 0, GLOW);
        }
    }

    private static String direction(Location from, Location to) {
        double angle = Math.toDegrees(Math.atan2(to.getX() - from.getX(), from.getZ() - to.getZ()));
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        return names[(int) Math.floorMod(Math.round(angle / 45), 8)];
    }
}
