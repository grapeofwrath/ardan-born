package dev.grapeofwrath.ardanborn.items;

import dev.grapeofwrath.ardanborn.Keys;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;

/// Items of which only one may exist in the world: the unique Rings of Power and the Silmaril.
///
/// Each has a generation, stored on the item and in `rings.yml` (the file keeps its old name, and its keys,
/// so nothing already recorded is lost). While an item of the current generation exists it can't be found
/// again. If it's lost (it leaves the world without being picked up, or nobody carries it for
/// [#ABANDONED_MS]), the generation goes up and it can be found again; any older copy that turns up later
/// crumbles. So there's never more than one.
public final class UniqueRelics implements Listener {
    /// Kept under its first name: unique rings already carry it.
    private static final NamespacedKey GENERATION = Keys.key("ring_generation");
    private static final long ABANDONED_MS = 7L * 24 * 60 * 60 * 1000;
    /// Ways a dropped relic can be removed that it shrugs off: item-clearing plugins, `/kill`, and the like.
    /// It is put straight back. (Falling out of the world loses it; being picked up or unloaded is normal.)
    private static final Set<EntityRemoveEvent.Cause> PUT_BACK = EnumSet.of(
            EntityRemoveEvent.Cause.PLUGIN, EntityRemoveEvent.Cause.DISCARD, EntityRemoveEvent.Cause.DEATH,
            EntityRemoveEvent.Cause.DESPAWN, EntityRemoveEvent.Cause.EXPLODE, EntityRemoveEvent.Cause.HIT);

    /// One kind of unique item: how to tell an item is one, and what its holder is told when a stale copy
    /// crumbles.
    private record Kind(Function<ItemStack, @Nullable String> idOf, Component crumbled) {}

    private static final List<Kind> KINDS = new ArrayList<>();
    /// Ids whose dropped item may be harmed after all (the One Ring in the fires of the Nether). The check
    /// returns true when it has dealt with the damage itself.
    private static final Map<String, BiPredicate<Item, EntityDamageEvent>> DAMAGE_RULES = new LinkedHashMap<>();

    private static Plugin plugin;
    private static File dataFile;
    private static final YamlConfiguration DATA = new YamlConfiguration();

    private UniqueRelics() {}

    /** Loads the records and starts watching. Safe to call more than once. */
    public static void register(Plugin plugin) {
        if (UniqueRelics.plugin != null) return;
        UniqueRelics.plugin = plugin;
        dataFile = new File(plugin.getDataFolder(), "rings.yml");
        if (dataFile.exists()) {
            try {
                DATA.load(dataFile);
            } catch (Exception e) {
                plugin.getLogger().severe("Could not read rings.yml: " + e.getMessage());
            }
        }
        UniqueRelics relics = new UniqueRelics();
        Bukkit.getPluginManager().registerEvents(relics, plugin);
        // Once a minute: note who carries what, crumble stale copies, release abandoned relics.
        Bukkit.getScheduler().runTaskTimer(plugin, relics::checkCarried, 1200L, 1200L);
    }

    /// Adds a kind of unique item. `idOf` gives the item's unique id, or null if it isn't one of this kind.
    public static void addKind(Function<ItemStack, @Nullable String> idOf, Component crumbled) {
        KINDS.add(new Kind(idOf, crumbled));
    }

    /// Lets a dropped relic be harmed in some way. The rule returns true when it has handled the damage.
    public static void addDamageRule(String id, BiPredicate<Item, EntityDamageEvent> rule) {
        DAMAGE_RULES.put(id, rule);
    }

    // ------------------------------------------------------------------ records

    /** The unique id of an item, or null if it isn't a unique relic. */
    public static @Nullable String idOf(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return null;
        for (Kind kind : KINDS) {
            String id = kind.idOf().apply(item);
            if (id != null) return id;
        }
        return null;
    }

    private static @Nullable Kind kindOf(ItemStack item) {
        for (Kind kind : KINDS) {
            if (kind.idOf().apply(item) != null) return kind;
        }
        return null;
    }

    public static int generation(String id) {
        return DATA.getInt(id + ".generation", 1);
    }

    /** Whether the current one is somewhere in the world, so it can't be found again. */
    public static boolean exists(String id) {
        return DATA.getBoolean(id + ".exists", false);
    }

    /// Marks a newly made item as the current one: it gets the generation, and is recorded as existing.
    public static void stamp(String id, ItemStack item) {
        item.editPersistentDataContainer(pdc -> pdc.set(GENERATION, PersistentDataType.INTEGER, generation(id)));
        DATA.set(id + ".exists", true);
        DATA.set(id + ".last-held", System.currentTimeMillis());
        save();
    }

    /// A copy from an older generation: the relic was lost and can be found again, so this one must go.
    public static boolean isStale(@Nullable ItemStack item) {
        String id = idOf(item);
        if (id == null) return false;
        Integer gen = item.getPersistentDataContainer().get(GENERATION, PersistentDataType.INTEGER);
        return gen == null || gen != generation(id);
    }

    /// It's gone: it can be found again, and any copy still around is now stale.
    public static void release(String id) {
        DATA.set(id + ".generation", generation(id) + 1);
        DATA.set(id + ".exists", false);
        save();
    }

    /// Admin: send a relic back into the loot pool. Any copy still around crumbles when next seen.
    public static void releaseNow(String id) {
        release(id);
        for (Player player : Bukkit.getOnlinePlayers()) crumbleStale(player, player.getInventory());
        for (World world : Bukkit.getWorlds()) {
            for (Item item : world.getEntitiesByClass(Item.class)) {
                if (isStale(item.getItemStack())) item.remove();
            }
        }
    }

    private static void save() {
        if (dataFile == null) return;
        try {
            DATA.save(dataFile);
        } catch (IOException e) {
            Bukkit.getLogger().severe("[ArdanBorn] Could not save rings.yml: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ keeping them safe

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(ItemSpawnEvent event) {
        ItemStack stack = event.getEntity().getItemStack();
        if (idOf(stack) == null) return;
        if (isStale(stack)) {
            event.setCancelled(true);
            return;
        }
        event.getEntity().setUnlimitedLifetime(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDespawn(ItemDespawnEvent event) {
        if (idOf(event.getEntity().getItemStack()) != null) event.setCancelled(true);
    }

    /// Unique relics can't burn, blow up or be crushed, unless a rule for that relic says otherwise.
    @EventHandler(priority = EventPriority.HIGH)
    public void onItemDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Item item)) return;
        String id = idOf(item.getItemStack());
        if (id == null) return;
        BiPredicate<Item, EntityDamageEvent> rule = DAMAGE_RULES.get(id);
        if (rule != null && !isStale(item.getItemStack()) && rule.test(item, event)) return;
        event.setCancelled(true);
        item.setFireTicks(0);
    }

    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        if (!(event.getEntity() instanceof Item item)) return;
        ItemStack stack = item.getItemStack();
        String id = idOf(stack);
        if (id == null || isStale(stack)) return;
        if (event.getCause() == EntityRemoveEvent.Cause.OUT_OF_WORLD) {
            release(id);
            return;
        }
        // An emptied stack was taken in somewhere (a hopper, a pickup), so there's nothing to put back.
        if (!PUT_BACK.contains(event.getCause()) || stack.isEmpty()) return;
        ItemStack copy = stack.clone();
        Location at = item.getLocation();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (isStale(copy) || at.getWorld() == null) return;
            Item back = at.getWorld().dropItem(at, copy);
            back.setVelocity(new Vector());
            back.setUnlimitedLifetime(true);
            back.setInvulnerable(true);
            back.setThrower(item.getThrower());
        });
    }

    /// Stale copies crumble on sight: when picked up, when their container opens, when their holder joins.
    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        ItemStack stack = event.getItem().getItemStack();
        if (!isStale(stack)) return;
        event.setCancelled(true);
        event.getItem().remove();
        Kind kind = kindOf(stack);
        if (event.getEntity() instanceof Player player && kind != null) player.sendMessage(kind.crumbled());
    }

    @EventHandler
    public void onOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player) crumbleStale(player, event.getInventory());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        crumbleStale(player, player.getInventory());
        crumbleStale(player, player.getEnderChest());
    }

    /// Tells a player that a stale copy of this item crumbled.
    public static void crumbled(Player player, ItemStack item) {
        Kind kind = kindOf(item);
        if (kind != null) player.sendMessage(kind.crumbled());
    }

    /// Removes stale copies from an inventory and tells the player, once for each kind that crumbled.
    private static void crumbleStale(Player player, Inventory inventory) {
        Set<Kind> crumbled = new LinkedHashSet<>();
        ItemStack[] contents = inventory.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isStale(contents[i])) {
                Kind kind = kindOf(contents[i]);
                if (kind != null) crumbled.add(kind);
                inventory.setItem(i, null);
            }
        }
        for (Kind kind : crumbled) player.sendMessage(kind.crumbled());
    }

    private void checkCarried() {
        long now = System.currentTimeMillis();
        Set<String> known = new LinkedHashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            crumbleStale(player, player.getInventory());
            for (ItemStack stack : player.getInventory().getContents()) {
                String id = idOf(stack);
                if (id != null) DATA.set(id + ".last-held", now);
            }
        }
        for (String id : DATA.getKeys(false)) known.add(id);
        boolean changed = false;
        for (String id : known) {
            if (!exists(id)) continue;
            long lastHeld = DATA.getLong(id + ".last-held", now);
            if (now - lastHeld > ABANDONED_MS) {
                release(id);
                changed = true;
            }
        }
        if (!changed) save();
    }
}
