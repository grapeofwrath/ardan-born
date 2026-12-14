package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.heritage.powers.shared.SoftFooted;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockReceiveGameEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.List;

/// The Boots of Beren, in which he went unheard through the wild and even into Angband. Leather boots in all but
/// name: whoever wears them is Soft-footed (see [SoftFooted]), so the sculk does not hear them walk, land, eat or
/// drink. Found only, never made.
public final class BootsOfBeren extends LoreItem {
    /// The worn brown of old leather. It may be dyed over like any leather.
    private static final Color LEATHER = Color.fromRGB(0x5A4632);

    public BootsOfBeren() {
        super("boots_of_beren", "Boots of Beren", TextColor.color(0x8FA37A), ItemRarity.EPIC, Material.LEATHER_BOOTS, null, 1);
    }

    @Override
    protected List<String> flavor() {
        return List.of("In these he went unheard,", "even into the halls of Angband.");
    }

    @Override
    protected List<String> uses() {
        return List.of("The sculk does not hear you", "walk, land, eat or drink");
    }

    @Override
    protected void finish(ItemStack item) {
        item.setData(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor(LEATHER));
    }

    @Override
    protected void setUp(Plugin plugin) {
        LoreLoot.chest(LoreLoot.tables("chests/ancient_city"), this::create, 0.10);
        LoreLoot.chest(LoreLoot.tables("chests/stronghold"), this::create, 0.10);
        LoreLoot.chest(LoreLoot.table("chests/woodland_mansion"), this::create, 0.10);
        LoreLoot.vault(LoreLoot.table("chests/trial_chambers/reward"), this::create, 0.10);
        LoreLoot.vault(LoreLoot.table("chests/trial_chambers/reward_ominous"), this::create, 0.10);
    }

    private boolean wears(Player player) {
        return is(player.getInventory().getBoots()) && enabled();
    }

    @EventHandler(ignoreCancelled = true)
    public void onHeard(BlockReceiveGameEvent event) {
        if (event.getEntity() instanceof Player player && SoftFooted.muffles(event.getEvent()) && wears(player)) {
            event.setCancelled(true);
        }
    }

    /// Race templates can't be set upon them; armor trims can.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSmith(PrepareSmithingEvent event) {
        if (is(event.getInventory().getInputEquipment()) && CustomItems.isCustom(event.getInventory().getInputTemplate())) {
            event.setResult(null);
        }
    }
}
