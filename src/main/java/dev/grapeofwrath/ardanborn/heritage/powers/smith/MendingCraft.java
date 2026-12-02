package dev.grapeofwrath.ardanborn.heritage.powers.smith;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Smith: self-mending craft. */
public final class MendingCraft extends BasePower {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final Map<UUID, Long> lastRepair = new HashMap<>();

    public MendingCraft() {
        super("mending_craft", "Mending Craft",
                "The good work of your hands endures. The item you hold and the armor you wear mend themselves, by 1 durability every 10 seconds.");
    }

    @Override
    public void tick(Player p) {
        long now = System.currentTimeMillis();
        Long last = lastRepair.get(p.getUniqueId());
        if (last != null && now - last < 10_000) return;
        lastRepair.put(p.getUniqueId(), now);
        for (EquipmentSlot slot : SLOTS) {
            ItemStack item = p.getInventory().getItem(slot);
            if (item.getType().isAir()) continue;
            if (item.getItemMeta() instanceof Damageable meta && meta.hasDamage()) {
                meta.setDamage(meta.getDamage() - 1);
                item.setItemMeta(meta);
                p.getInventory().setItem(slot, item);
            }
        }
    }

    @Override
    public void lose(Player player) {
        lastRepair.remove(player.getUniqueId());
    }
}
