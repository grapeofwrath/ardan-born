package dev.grapeofwrath.ardanborn.enchantments;

import dev.grapeofwrath.ardanborn.Keys;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry.EnchantmentCost;
import io.papermc.paper.registry.event.RegistryComposeEvent;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.registry.keys.EnchantmentKeys;
import io.papermc.paper.registry.keys.tags.ItemTypeTagKeys;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.set.RegistrySet;
import io.papermc.paper.registry.tag.TagKey;
import io.papermc.paper.tag.TagEntry;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemType;

import java.util.List;

/// Registers the [CustomEnchant]s at bootstrap, with two item tags of our own for what no vanilla tag covers.
public final class EnchantRegistration {
    /// Bows and crossbows.
    private static final TagKey<ItemType> RANGED = TagKey.create(RegistryKey.ITEM, Key.key(Keys.NAMESPACE, "enchantable/ranged"));
    /// Pickaxes and shovels.
    private static final TagKey<ItemType> DIGGING = TagKey.create(RegistryKey.ITEM, Key.key(Keys.NAMESPACE, "enchantable/digging"));

    private EnchantRegistration() {}

    public static void register(BootstrapContext context) {
        var lifecycle = context.getLifecycleManager();
        lifecycle.registerEventHandler(LifecycleEvents.TAGS.preFlatten(RegistryKey.ITEM), event -> {
            var tags = event.registrar();
            tags.setTag(RANGED, List.of(TagEntry.tagEntry(ItemTypeTagKeys.ENCHANTABLE_BOW),
                    TagEntry.tagEntry(ItemTypeTagKeys.ENCHANTABLE_CROSSBOW)));
            tags.setTag(DIGGING, List.of(TagEntry.tagEntry(ItemTypeTagKeys.PICKAXES),
                    TagEntry.tagEntry(ItemTypeTagKeys.SHOVELS)));
        });
        lifecycle.registerEventHandler(RegistryEvents.ENCHANTMENT.compose().newHandler(event -> {
            for (CustomEnchant each : CustomEnchant.values()) {
                event.registry().register(each.key(), b -> {
                    int max = each.maxLevel();
                    // Higher offers are likelier to hold one: none needs fewer than 10 levels of power.
                    int per = max == 1 ? 0 : Math.max(6, 24 / max);
                    int base = max == 1 ? 15 : 10;
                    b.description(Component.text(each.title()))
                            .supportedItems(items(event, each.fits()))
                            .maxLevel(max)
                            .weight(each.weight())
                            .anvilCost(each.weight() <= 2 ? 4 : 2)
                            .minimumCost(EnchantmentCost.of(base, per))
                            .maximumCost(EnchantmentCost.of(base + 50, per))
                            .activeSlots(slots(each.fits()));
                    if (each == CustomEnchant.CINDERWALK) {
                        b.exclusiveWith(RegistrySet.keySet(RegistryKey.ENCHANTMENT, EnchantmentKeys.FROST_WALKER));
                    } else if (each == CustomEnchant.TIDEGATE) {
                        // A Riptide trident can't be thrown.
                        b.exclusiveWith(RegistrySet.keySet(RegistryKey.ENCHANTMENT, EnchantmentKeys.RIPTIDE));
                    }
                });
            }
        }));
    }

    private static RegistryKeySet<ItemType> items(RegistryComposeEvent<?, ?> event, CustomEnchant.Fits fits) {
        return event.getOrCreateTag(switch (fits) {
            case MELEE -> ItemTypeTagKeys.ENCHANTABLE_WEAPON;
            case SWORDS -> ItemTypeTagKeys.SWORDS;
            case RANGED -> RANGED;
            case BOW -> ItemTypeTagKeys.ENCHANTABLE_BOW;
            case TRIDENT -> ItemTypeTagKeys.ENCHANTABLE_TRIDENT;
            case MINING -> ItemTypeTagKeys.ENCHANTABLE_MINING;
            case DIGGING -> DIGGING;
            case AXES -> ItemTypeTagKeys.AXES;
            case HEAD -> ItemTypeTagKeys.ENCHANTABLE_HEAD_ARMOR;
            case CHEST -> ItemTypeTagKeys.ENCHANTABLE_CHEST_ARMOR;
            case LEGS -> ItemTypeTagKeys.ENCHANTABLE_LEG_ARMOR;
            case FEET -> ItemTypeTagKeys.ENCHANTABLE_FOOT_ARMOR;
            case ARMOR -> ItemTypeTagKeys.ENCHANTABLE_ARMOR;
        });
    }

    private static EquipmentSlotGroup slots(CustomEnchant.Fits fits) {
        return switch (fits) {
            case MELEE, SWORDS, TRIDENT, MINING, DIGGING, AXES -> EquipmentSlotGroup.MAINHAND;
            case RANGED, BOW -> EquipmentSlotGroup.HAND;
            case HEAD -> EquipmentSlotGroup.HEAD;
            case CHEST -> EquipmentSlotGroup.CHEST;
            case LEGS -> EquipmentSlotGroup.LEGS;
            case FEET -> EquipmentSlotGroup.FEET;
            case ARMOR -> EquipmentSlotGroup.ARMOR;
        };
    }
}
