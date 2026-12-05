package dev.grapeofwrath.ardanborn.armor;

import dev.grapeofwrath.ardanborn.weapons.runes.Runes;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.SmithingInventory;

/// Builds smithing results for set templates, and refreshes set pieces after vanilla upgrades.
public final class ArmorSmithingListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepare(PrepareSmithingEvent event) {
        SmithingInventory inventory = event.getInventory();
        ItemStack template = inventory.getInputTemplate();
        ItemStack base = inventory.getInputEquipment();

        ArmorSet set = ArmorSets.byTemplate(template);
        // Race templates also upgrade tools and weapons (Arkenstone + pickaxe); those are built in
        // weapons.ToolUpgrades, so only armor bases (or an empty slot) are handled here.
        if (set != null && (base == null || base.isEmpty() || ArmorTier.slotOf(base) != null)) {
            ItemStack addition = inventory.getInputMineral();
            boolean valid = base != null && ArmorTier.of(base.getType()) != null
                    && !CustomArmor.isSetPiece(base)
                    && (addition == null || addition.isEmpty());
            event.setResult(valid ? Runes.withRuneLore(CustomArmor.apply(base.asOne(), set)) : null);
            return;
        }

        // Netherite upgrade of a piece on another base material (leather boots, turtle shell, spyglass).
        if (template != null && template.getType() == Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE
                && ArmorSets.isUpgradeable(base)) {
            ItemStack addition = inventory.getInputMineral();
            EquipmentSlot slot = ArmorTier.slotOf(base);
            if (addition == null || addition.getType() != Material.NETHERITE_INGOT || slot == null) {
                event.setResult(null);
                return;
            }
            ItemStack upgraded = base.asOne();
            CustomArmor.applyTierStats(upgraded, ArmorTier.NETHERITE, slot);
            CustomArmor.updateDefaultDye(upgraded, CustomArmor.setOf(upgraded), ArmorTier.DIAMOND, ArmorTier.NETHERITE);
            event.setResult(Runes.withRuneLore(CustomArmor.refresh(upgraded)));
            return;
        }

        // Vanilla upgrades (netherite) copy our data onto the result; update its name and lore.
        ItemStack result = event.getResult();
        if (CustomArmor.isSetPiece(result)) {
            event.setResult(Runes.withRuneLore(CustomArmor.refresh(result.clone())));
        }
    }
}
