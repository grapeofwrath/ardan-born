package dev.grapeofwrath.ardanborn.items;

import dev.grapeofwrath.ardanborn.Keys;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.inventory.GrindstoneInventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/// The grindstone takes enchantments, not what makes an item ours. Purpur's `grindstone.remove-attributes` also
/// strips custom data (our tags and runes), attribute modifiers (an armor piece's armor points), custom model
/// data and dye from the result, which turns an Arkenstone helmet into a plain helmet with no armor. For our
/// items these are put back from the input the result is made from; the enchantments stay removed. On Paper,
/// or with that setting off, nothing changes.
public final class GrindstoneGuard implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepare(PrepareGrindstoneEvent event) {
        ItemStack result = event.getResult();
        if (isEmpty(result)) return;
        ItemStack source = source(event.getInventory());
        if (source == null || source.getType() != result.getType() || !isOurs(source)) return;

        ItemStack fixed = result.clone();
        fixed.editPersistentDataContainer(pdc -> source.getPersistentDataContainer().copyTo(pdc, true));
        restore(source, fixed, DataComponentTypes.ATTRIBUTE_MODIFIERS);
        restore(source, fixed, DataComponentTypes.CUSTOM_MODEL_DATA);
        restore(source, fixed, DataComponentTypes.DYED_COLOR);
        event.setResult(fixed);
    }

    /// The input vanilla builds the result from: the upper one, or the lower when the upper is empty.
    private static @Nullable ItemStack source(GrindstoneInventory grindstone) {
        ItemStack upper = grindstone.getUpperItem();
        return isEmpty(upper) ? grindstone.getLowerItem() : upper;
    }

    private static boolean isOurs(ItemStack item) {
        return item.getPersistentDataContainer().getKeys().stream()
                .anyMatch(key -> key.getNamespace().equals(Keys.NAMESPACE));
    }

    /// Gives `to` the same state of `type` as `from`: its value, removed, or the item type's default.
    private static <T> void restore(ItemStack from, ItemStack to, DataComponentType.Valued<T> type) {
        if (!from.isDataOverridden(type)) {
            to.resetData(type);
            return;
        }
        T value = from.getData(type);
        if (value != null) to.setData(type, value);
        else to.unsetData(type);
    }

    private static boolean isEmpty(@Nullable ItemStack item) {
        return item == null || item.isEmpty();
    }
}
