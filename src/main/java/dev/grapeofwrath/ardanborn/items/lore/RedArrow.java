package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.items.Summons;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PotionContents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.List;

/// The Red Arrow, Gondor's token of need. Used once, it calls four wolves to fight beside you for 2 minutes;
/// then they go, and leave nothing behind.
public final class RedArrow extends LoreItem {
    private static final int WOLVES = 4;
    private static final long STAY_TICKS = 2400;
    private static final double CHEST_CHANCE = 0.15;

    public RedArrow() {
        super("red_arrow", "Red Arrow", TextColor.color(0xD04030), ItemRarity.RARE, Material.PRISMARINE_CRYSTALS,
                Material.TIPPED_ARROW, 16);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Feathered black, barbed with steel,", "and its point painted red.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Right-click: wolves come to fight", "beside you for a while");
    }

    @Override
    protected void finish(ItemStack item) {
        // The tipped arrow's look takes its color from this.
        item.setData(DataComponentTypes.POTION_CONTENTS,
                PotionContents.potionContents().customColor(Color.fromRGB(0xC0201A)).build());
    }

    @Override
    protected void setUp(Plugin plugin) {
        LoreLoot.chest(LoreLoot.table("chests/pillager_outpost"), this::create, CHEST_CHANCE);
        LoreLoot.chest(LoreLoot.table("chests/woodland_mansion"), this::create, CHEST_CHANCE);
        LoreLoot.chest(LoreLoot.table("chests/village/village_plains_house"), this::create, 0.05);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!is(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !enabled()) return;
        Location at = player.getLocation();
        for (int i = 0; i < WOLVES; i++) {
            double angle = Math.PI * 2 * i / WOLVES;
            Location spot = at.clone().add(Math.cos(angle) * 2, 0, Math.sin(angle) * 2);
            Wolf wolf = player.getWorld().spawn(spot, Wolf.class, w -> {
                w.setOwner(player);
                w.setTamed(true);
                w.customName(Component.text("Wolf of the Muster", TextColor.color(0xD04030)));
                w.setPersistent(false);
            });
            Summons.bind(wolf, STAY_TICKS);
            player.getWorld().spawnParticle(Particle.CLOUD, spot.clone().add(0, 0.5, 0), 6, 0.3, 0.3, 0.3, 0.02);
        }
        player.getWorld().playSound(at, Sound.ENTITY_WOLF_GROWL, 1.2f, 0.9f);
        if (player.getGameMode() != GameMode.CREATIVE) player.getInventory().getItemInMainHand().subtract();
    }
}
