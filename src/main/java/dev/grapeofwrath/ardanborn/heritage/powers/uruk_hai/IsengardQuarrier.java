package dev.grapeofwrath.ardanborn.heritage.powers.uruk_hai;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.inventory.ItemStack;

import java.util.EnumSet;
import java.util.Set;

/// Uruk-hai: they delved the pits of Isengard with their own hands.
///
/// Without a pickaxe, natural stone breaks as quickly as with a wooden one and drops what it would drop to one.
/// The speed is set as the digging starts, from what is being dug and with what.
public final class IsengardQuarrier extends BasePower {
    private static final NamespacedKey SPEED = Keys.key("isengard_quarrier");
    /// A wooden pickaxe on stone against a bare hand: (2 / 30) / (1 / 100).
    private static final double HAND_TO_WOODEN_PICK = 100.0 / 15.0 - 1;
    private static final ItemStack WOODEN_PICKAXE = ItemStack.of(Material.WOODEN_PICKAXE);
    private static final Set<Material> STONE = EnumSet.of(
            Material.STONE, Material.DEEPSLATE, Material.TUFF, Material.GRANITE, Material.DIORITE, Material.ANDESITE,
            Material.SANDSTONE, Material.RED_SANDSTONE, Material.BLACKSTONE, Material.NETHERRACK);

    public IsengardQuarrier() {
        super("isengard_quarrier", "Isengard Quarrier",
                "The pits of Isengard were delved by such hands as yours. You break stone, deepslate, tuff, granite, diorite, andesite, sandstone, blackstone and netherrack without a pickaxe, as swiftly as with one of wood, and they yield to you what they would yield to it.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(BlockDamageEvent.class, BlockDamageEvent::getPlayer, (p, e) ->
                Effects.modifier(p, Attribute.BLOCK_BREAK_SPEED, SPEED, bare(p, e.getBlock()) ? HAND_TO_WOODEN_PICK : 0,
                        AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        hooks.onActive(BlockBreakEvent.class, BlockBreakEvent::getPlayer, (p, e) -> {
            Block block = e.getBlock();
            if (!bare(p, block) || !e.isDropItems()) return;
            e.setDropItems(false);
            for (ItemStack drop : block.getDrops(WOODEN_PICKAXE, p)) {
                block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), drop);
            }
        });
    }

    @Override
    public void lose(Player player) {
        Effects.modifier(player, Attribute.BLOCK_BREAK_SPEED, SPEED, 0, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
    }

    /// Stone, dug with anything but a pickaxe.
    private static boolean bare(Player p, Block block) {
        return STONE.contains(block.getType())
                && !Tag.ITEMS_PICKAXES.isTagged(p.getInventory().getItemInMainHand().getType());
    }
}
