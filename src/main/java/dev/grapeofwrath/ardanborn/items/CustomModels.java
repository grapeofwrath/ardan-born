package dev.grapeofwrath.ardanborn.items;

import dev.grapeofwrath.ardanborn.Keys;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.Equippable;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/// `resource-pack.custom-models`: ArdanBorn items and worn armor drawn from the ArdanBorn item pack, under its
/// own names, so that no other pack's changes to vanilla items can clash with it.
///
/// On, each item's model becomes `ardanborn:<custom model data>/<vanilla model>` (the pack's
/// `assets/ardanborn/items/...`), and a set piece's worn look `ardanborn:<custom model data>_<vanilla look>`
/// (`assets/ardanborn/equipment/...`). The vanilla ones are kept on the item, so that turning it off puts them
/// back. Items change as players carry them, when a container is opened or its chunk loaded, as they drop to
/// the ground, and as frames, mobs and armor stands are loaded.
public final class CustomModels implements Listener {
    private static final NamespacedKey VANILLA_MODEL = Keys.key("vanilla_model");
    private static final NamespacedKey VANILLA_TYPE = Keys.key("vanilla_type");
    private static final NamespacedKey VANILLA_ASSET = Keys.key("vanilla_asset");
    private static final UUID PACK_ID = UUID.fromString("5d0c7a52-3f0e-4e0b-9a6c-2b8f4a1d6e02");

    private static boolean enabled;
    private static boolean registered;
    private static @Nullable ResourcePackInfo pack;

    private CustomModels() {}

    public static void register(JavaPlugin plugin) {
        load(plugin);
        registered = true;
        Bukkit.getPluginManager().registerEvents(new CustomModels(), plugin);
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) update(player.getInventory());
        }, 40L, 20L);
    }

    /// Reads `resource-pack`, on start and on reload. Without a URL the switch stays off, since players would
    /// have no pack to draw the items with.
    public static void load(JavaPlugin plugin) {
        boolean before = enabled;
        loadSettings(plugin);
        // On a reload that turns it on or off, everything already in the world changes at once.
        if (registered && before != enabled) updateLoaded();
    }

    private static void loadSettings(JavaPlugin plugin) {
        var config = plugin.getConfig();
        String url = config.getString("resource-pack.url", "").trim();
        String sha1 = config.getString("resource-pack.sha1", "").trim();
        boolean wanted = config.getBoolean("resource-pack.custom-models", false);
        pack = null;
        enabled = false;
        if (!wanted) return;
        if (url.isEmpty()) {
            plugin.getLogger().warning("resource-pack.custom-models is on, but resource-pack.url is empty: items keep their vanilla look.");
            return;
        }
        try {
            pack = sha1.isEmpty() ? ResourcePackInfo.resourcePackInfo(PACK_ID, URI.create(url), "")
                    : ResourcePackInfo.resourcePackInfo(PACK_ID, URI.create(url), sha1);
            enabled = true;
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("resource-pack.url is not a valid URL: " + e.getMessage());
        }
    }

    public static boolean enabled() {
        return enabled;
    }

    /** Offers the item pack, which is required while custom models are on. Returns whether it was offered. */
    public static boolean send(Player player) {
        if (!enabled || pack == null) return false;
        player.sendResourcePacks(ResourcePackRequest.resourcePackRequest()
                .packs(pack)
                .required(true)
                .prompt(Component.text("The ArdanBorn items. Without it they can't be drawn."))
                .build());
        return true;
    }

    public static boolean isItemPack(UUID id) {
        return PACK_ID.equals(id);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        update(event.getInventory());
    }

    /// Dropped items, as they come into the world.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(org.bukkit.event.entity.ItemSpawnEvent event) {
        update(event.getEntity());
    }

    /// What lies on the ground, hangs in frames, or is worn and held by mobs and armor stands, as it is loaded.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntities(org.bukkit.event.world.EntitiesLoadEvent event) {
        for (org.bukkit.entity.Entity entity : event.getEntities()) update(entity);
    }

    /// Chests and the like, as their chunk is loaded.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunk(org.bukkit.event.world.ChunkLoadEvent event) {
        if (event.isNewChunk()) return; // nothing of ours lies in a chunk just made
        updateBlocks(event.getChunk());
    }

    /// Everything loaded, when the setting is changed by a reload.
    private static void updateLoaded() {
        for (org.bukkit.World world : Bukkit.getWorlds()) {
            for (org.bukkit.entity.Entity entity : world.getEntities()) update(entity);
            for (org.bukkit.Chunk chunk : world.getLoadedChunks()) updateBlocks(chunk);
        }
    }

    private static void updateBlocks(org.bukkit.Chunk chunk) {
        for (org.bukkit.block.BlockState state : chunk.getTileEntities(false)) {
            if (state instanceof org.bukkit.block.Container container) update(container.getInventory());
        }
    }

    /// An entity's items: an item on the ground, a framed item, what a creature wears and holds, and what a
    /// cart or boat carries.
    private static void update(org.bukkit.entity.Entity entity) {
        switch (entity) {
            case org.bukkit.entity.Item item -> {
                ItemStack stack = item.getItemStack();
                if (change(stack)) item.setItemStack(stack);
            }
            case org.bukkit.entity.ItemFrame frame -> {
                ItemStack stack = frame.getItem();
                if (change(stack)) frame.setItem(stack, false);
            }
            case org.bukkit.entity.LivingEntity living when !(living instanceof Player) -> {
                var equipment = living.getEquipment();
                if (equipment == null) return;
                for (org.bukkit.inventory.EquipmentSlot slot : org.bukkit.inventory.EquipmentSlot.values()) {
                    if (!living.canUseEquipmentSlot(slot)) continue;
                    ItemStack stack = equipment.getItem(slot);
                    if (change(stack)) equipment.setItem(slot, stack, true);
                }
            }
            case org.bukkit.inventory.InventoryHolder holder -> update(holder.getInventory());
            default -> {
            }
        }
    }

    /// Brings one item to the current setting; returns whether it changed.
    private static boolean change(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !isOurs(item)) return false;
        return enabled ? apply(item) : revert(item);
    }

    /// Brings every ArdanBorn item in an inventory to the current setting.
    public static void update(Inventory inventory) {
        ItemStack[] contents = inventory.getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (change(item)) inventory.setItem(i, item);
        }
    }

    /// Ours: it has a custom model data string, and ArdanBorn data.
    private static boolean isOurs(ItemStack item) {
        if (cmd(item) == null) return false;
        for (NamespacedKey key : item.getPersistentDataContainer().getKeys()) {
            if (key.getNamespace().equals(Keys.NAMESPACE)) return true;
        }
        return false;
    }

    private static @Nullable String cmd(ItemStack item) {
        CustomModelData data = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        List<String> strings = data == null ? List.of() : data.strings();
        return strings.isEmpty() ? null : strings.getFirst();
    }

    private static Key currentModel(ItemStack item) {
        Key model = item.getData(DataComponentTypes.ITEM_MODEL);
        return model != null ? model : item.getType().getKey();
    }

    /// The vanilla model the item would show without the pack. If the item's material has changed since the
    /// model was recorded (a smithing upgrade), and the record was simply that material, the new one is used.
    private static Key vanillaModel(ItemStack item) {
        Key current = currentModel(item);
        if (!current.namespace().equals(Keys.NAMESPACE)) return current;
        var pdc = item.getPersistentDataContainer();
        String model = pdc.get(VANILLA_MODEL, PersistentDataType.STRING);
        String type = pdc.get(VANILLA_TYPE, PersistentDataType.STRING);
        String now = item.getType().getKey().toString();
        if (model == null) return item.getType().getKey();
        if (type != null && !type.equals(now) && model.equals(type)) return item.getType().getKey();
        return NamespacedKey.fromString(model);
    }

    private static boolean apply(ItemStack item) {
        String cmd = cmd(item);
        Key vanilla = vanillaModel(item);
        Key wanted = new NamespacedKey(Keys.NAMESPACE, cmd + "/" + vanilla.value());
        boolean changed = false;
        if (!wanted.equals(currentModel(item))) {
            String type = item.getType().getKey().toString();
            item.editPersistentDataContainer(pdc -> {
                pdc.set(VANILLA_MODEL, PersistentDataType.STRING, vanilla.toString());
                pdc.set(VANILLA_TYPE, PersistentDataType.STRING, type);
            });
            item.setData(DataComponentTypes.ITEM_MODEL, wanted);
            changed = true;
        }
        Equippable worn = item.getData(DataComponentTypes.EQUIPPABLE);
        Key asset = worn == null ? null : worn.assetId();
        if (asset != null) {
            Key vanillaAsset = asset.namespace().equals(Keys.NAMESPACE) ? vanillaAsset(item) : asset;
            Key wantedAsset = vanillaAsset == null ? null
                    : new NamespacedKey(Keys.NAMESPACE, cmd + "_" + vanillaAsset.value());
            if (wantedAsset != null && !wantedAsset.equals(asset)) {
                item.editPersistentDataContainer(pdc ->
                        pdc.set(VANILLA_ASSET, PersistentDataType.STRING, vanillaAsset.toString()));
                item.setData(DataComponentTypes.EQUIPPABLE, worn.toBuilder().assetId(wantedAsset).build());
                changed = true;
            }
        }
        return changed;
    }

    /// The vanilla worn look: the one recorded, unless the material has changed, when it is the new material's.
    private static @Nullable Key vanillaAsset(ItemStack item) {
        var pdc = item.getPersistentDataContainer();
        String type = pdc.get(VANILLA_TYPE, PersistentDataType.STRING);
        if (type != null && !type.equals(item.getType().getKey().toString())) {
            Equippable own = item.getType().getDefaultData(DataComponentTypes.EQUIPPABLE);
            if (own != null && own.assetId() != null) return own.assetId();
        }
        String recorded = pdc.get(VANILLA_ASSET, PersistentDataType.STRING);
        return recorded == null ? null : NamespacedKey.fromString(recorded);
    }

    private static boolean revert(ItemStack item) {
        boolean changed = false;
        if (currentModel(item).namespace().equals(Keys.NAMESPACE)) {
            Key vanilla = vanillaModel(item);
            if (vanilla.equals(item.getType().getKey())) item.unsetData(DataComponentTypes.ITEM_MODEL);
            else item.setData(DataComponentTypes.ITEM_MODEL, vanilla);
            changed = true;
        }
        Equippable worn = item.getData(DataComponentTypes.EQUIPPABLE);
        if (worn != null && worn.assetId() != null && worn.assetId().namespace().equals(Keys.NAMESPACE)) {
            Key vanillaAsset = vanillaAsset(item);
            item.setData(DataComponentTypes.EQUIPPABLE, worn.toBuilder().assetId(vanillaAsset).build());
            changed = true;
        }
        if (changed) {
            item.editPersistentDataContainer(pdc -> {
                pdc.remove(VANILLA_MODEL);
                pdc.remove(VANILLA_TYPE);
                pdc.remove(VANILLA_ASSET);
            });
        }
        return changed;
    }
}
