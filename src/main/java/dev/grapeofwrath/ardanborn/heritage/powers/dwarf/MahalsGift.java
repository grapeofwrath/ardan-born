package dev.grapeofwrath.ardanborn.heritage.powers.dwarf;

import dev.grapeofwrath.ardanborn.Ores;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

/** Dwarves: Aulë, whom they call Mahal, made them for the deep places. */
public final class MahalsGift extends BasePower {
    public MahalsGift() {
        super("mahals_gift", "Mahal's Gift",
                "Aulë, whom the Dwarves name Mahal, gave them an eye for the vein. Ores yield to you as though your tool had one more level of Fortune.");
    }

    /// Like one more level of Fortune: as vanilla rolls it, double a third of the time.
    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(BlockDropItemEvent.class, BlockDropItemEvent::getPlayer, (_, e) -> {
            Material ore = e.getBlockState().getType();
            if (!Ores.isOre(ore) || ThreadLocalRandom.current().nextInt(3) != 0) return;
            for (Item drop : e.getItems()) {
                ItemStack stack = drop.getItemStack();
                if (stack.getType() == ore) continue; // Silk Touch: the ore block itself
                stack.setAmount(Math.min(stack.getMaxStackSize(), stack.getAmount() * 2));
                drop.setItemStack(stack);
            }
        });
    }
}
