package dev.grapeofwrath.ardanborn.heritage.powers.loremaster;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.LoremasterTable;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.enchantments.EnchantmentOffer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.EnchantmentView;

import java.util.Map;

/// Loremaster: the whole of each offer at the enchanting table is seen. The table's hint can name only one
/// enchantment, so each second it names the next. The offers are rolled by [LoremasterTable], which also gives a
/// Loremaster exactly what was shown.
public final class Foreknowledge extends BasePower {
    public Foreknowledge() {
        super("foreknowledge", "Foreknowledge",
                "The wise read what is written before it is set down. At the enchanting table each offer names in turn, one each second, every enchantment that it will give; and what it names it gives.");
    }

    @Override
    public void hooks(Hooks hooks) {
        // Any Loremaster's offers are rolled here, whichever of its powers they have.
        hooks.always(PrepareItemEnchantEvent.class, EventPriority.HIGH, false, e -> {
            Player player = e.getEnchanter();
            if (!LoremasterTable.reads(player)) return;
            EnchantmentOffer[] shown = e.getOffers();
            EnchantmentOffer[] rolled = LoremasterTable.offers(player, e.getItem(), e.getView().getEnchantmentSeed(), shown, 0);
            System.arraycopy(rolled, 0, shown, 0, shown.length);
        });
        hooks.always(EnchantItemEvent.class, EventPriority.LOW, false, e -> {
            Player player = e.getEnchanter();
            if (!LoremasterTable.reads(player) || !(e.getView() instanceof EnchantmentView view)) return;
            int slot = e.whichButton();
            EnchantmentOffer[] offers = view.getOffers();
            int cost = slot < offers.length && offers[slot] != null ? offers[slot].getCost() : e.getExpLevelCost();
            Map<Enchantment, Integer> rolled = LoremasterTable.roll(player, e.getItem(), view.getEnchantmentSeed(), slot, cost);
            if (rolled.isEmpty()) return;
            e.getEnchantsToAdd().clear();
            e.getEnchantsToAdd().putAll(rolled);
        });
    }

    @Override
    public void tick(Player player) {
        if (!(player.getOpenInventory() instanceof EnchantmentView view)) return;
        ItemStack item = view.getTopInventory().getItem();
        if (item == null || item.isEmpty()) return;
        EnchantmentOffer[] shown = view.getOffers();
        boolean any = false;
        for (EnchantmentOffer offer : shown) any |= offer != null;
        if (!any) return;
        int turn = (int) (player.getWorld().getGameTime() / 20);
        view.setOffers(LoremasterTable.offers(player, item, view.getEnchantmentSeed(), shown, turn));
    }
}
