package dev.grapeofwrath.ardanborn.items.lore;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/// Every lore item, and setting them up.
public final class LoreItems {
    private static final List<LoreItem> ALL = List.of(
            new Lembas(), new PrancingPonyAle(), new RangersSalve(), new GaladhrimArrows(), new StaffOfRadagast(), new StaffOfGandalf(), new BridleOfAsfaloth(),
            new Palantir(), new RedArrow(), new HornOfUlumuri(), new StoneOfErech(), new PukelMan(),
            new DragonHelm(), new DragonScaleShield(), new BootsOfBeren(), new Silmaril(), new HealingHerbs(),
            new NoteInABottle(), new FishAndChips(), new SmokedSalmon(), new Miruvor(), new MapOfMoonLetters());

    private LoreItems() {}

    public static void registerAll(Plugin plugin) {
        var pm = Bukkit.getPluginManager();
        pm.registerEvents(new LoreLoot(), plugin);
        for (LoreItem item : ALL) {
            pm.registerEvents(item, plugin);
            item.setUp(plugin);
        }
    }

    /** `/ardanborn give` ids. */
    public static Map<String, Supplier<ItemStack>> giveableItems() {
        Map<String, Supplier<ItemStack>> items = new LinkedHashMap<>();
        for (LoreItem item : ALL) items.put(item.id(), item::create);
        return items;
    }

    /// A new one of the lore item with this id, for powers that hand them out (a Fisherman's catch).
    public static ItemStack create(String id) {
        for (LoreItem item : ALL) {
            if (item.id().equals(id)) return item.create();
        }
        throw new IllegalArgumentException("No lore item " + id);
    }

    /** Their ids, so the config can switch them off. */
    public static Set<String> ids() {
        Set<String> ids = new LinkedHashSet<>();
        for (LoreItem item : ALL) ids.add(item.id());
        return ids;
    }
}
