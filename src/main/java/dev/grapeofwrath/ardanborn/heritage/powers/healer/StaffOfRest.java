package dev.grapeofwrath.ardanborn.heritage.powers.healer;

import dev.grapeofwrath.ardanborn.afflictions.MorgulWound;
import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Notices;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Healer: "the hands of the king are the hands of a healer". */
public final class StaffOfRest extends BasePower {
    private final Cooldown others = Cooldown.forPower("The Staff of Rest");
    private final Cooldown channel = Cooldown.forPower("The Staff's channel");
    /// The tick of each player's last staff click on another player.
    private final Map<UUID, Integer> touched = new HashMap<>();
    private static final String STAFF_NAME = "Staff of Rest";
    private static final String STAFF_MODEL = "staff_of_rest";
    private static final double CHANNEL_RANGE = 8;
    private static final double CHANNEL_AMOUNT = 6.0; // 3 hearts

    public StaffOfRest() {
        super("hands_of_the_healer", "Staff of Rest",
                "Name a Stick \"Staff of Rest\" at an anvil, and in your hand it is a staff of healing. Right-click a player, and you grant Regeneration II, cure Poison and Wither, and hold back a Morgul wound (15 seconds must pass ere you do so again, and 10 minutes for the same wound). Sneak and right-click, and you and players within 8 blocks are healed 3 hearts, and the undead nearby are seared (60 seconds).");
    }

    @Override
    public void hooks(Hooks hooks) {
        // Marks a stick as it is named, and takes the mark off one that is named something else: for anyone, so
        // a staff looks the part in any hand.
        hooks.always(PrepareAnvilEvent.class, e -> {
            ItemStack result = e.getResult();
            if (result == null || result.getType() != Material.STICK || CustomItems.isCustom(result)) return;
            ItemStack stick = result.clone();
            if (isStaff(stick)) mark(stick);
            else if (marked(stick)) stick.unsetData(DataComponentTypes.CUSTOM_MODEL_DATA);
            else return;
            e.setResult(stick);
        });

        // Sneaking is left to the channel: the client reports a click on a player as a use of the item too.
        hooks.on(PlayerInteractEntityEvent.class, EventPriority.LOWEST, true,
                e -> e.getHand() == EquipmentSlot.HAND && e.getRightClicked() instanceof Player
                        && holdsStaff(e.getPlayer()) ? e.getPlayer() : null,
                (p, e) -> {
                    mark(p.getInventory().getItemInMainHand());
                    touched.put(p.getUniqueId(), Bukkit.getCurrentTick());
                    if (p.isSneaking()) return;
                    e.setCancelled(true);
                    if (others.tryUse(p, 15_000)) heal(p, (Player) e.getRightClicked());
                });

        // A click with the staff doesn't mount a Great Eagle.
        hooks.always(EntityMountEvent.class, EventPriority.NORMAL, true, e -> {
            if (!(e.getMount() instanceof Player)) return;
            Integer tick = touched.get(e.getEntity().getUniqueId());
            // The off-hand's part of the click can come a tick later.
            if (tick != null && Bukkit.getCurrentTick() - tick <= 1) e.setCancelled(true);
        });

        hooks.always(PlayerQuitEvent.class, e -> touched.remove(e.getPlayer().getUniqueId()));

        hooks.on(PlayerInteractEvent.class,
                e -> e.getHand() == EquipmentSlot.HAND && Powers.isRightClick(e.getAction())
                        && e.getPlayer().isSneaking() && holdsStaff(e.getPlayer()) ? e.getPlayer() : null,
                (p, _) -> {
                    mark(p.getInventory().getItemInMainHand());
                    if (channel.tryUse(p, 60_000)) channel(p);
                });
    }

    private static void heal(Player healer, Player target) {
        target.removePotionEffect(PotionEffectType.POISON);
        target.removePotionEffect(PotionEffectType.WITHER);
        if (MorgulWound.isWounded(target) && !MorgulWound.holdBack(target)) {
            Notices.actionBar(healer, Component.text("The wound will not yet heed your staff.", NamedTextColor.GRAY));
        }
        Powers.effect(target, PotionEffectType.REGENERATION, 160, 1);
        target.getWorld().spawnParticle(Particle.HEART, target.getLocation().add(0, 1.8, 0), 6, 0.3, 0.3, 0.3, 0);
    }

    /// A stick named "Staff of Rest" at an anvil, so ordinary sticks never set it off. Capitals don't matter.
    private static boolean isStaff(ItemStack item) {
        if (item.getType() != Material.STICK || CustomItems.isCustom(item)) return false;
        Component name = item.getData(DataComponentTypes.CUSTOM_NAME);
        return name != null && PlainTextComponentSerializer.plainText().serialize(name).strip()
                .equalsIgnoreCase(STAFF_NAME);
    }

    /// Holding one in the main hand.
    private static boolean holdsStaff(Player p) {
        return isStaff(p.getInventory().getItemInMainHand());
    }

    private static boolean marked(ItemStack item) {
        CustomModelData data = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        return data != null && data.strings().contains(STAFF_MODEL);
    }

    /// Lets a resource pack give the staff a look of its own. Done on use too, for a staff named before
    /// staffs were marked, or by a command.
    private static void mark(ItemStack item) {
        if (item.hasData(DataComponentTypes.CUSTOM_MODEL_DATA)) return;
        item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, CustomModelData.customModelData().addString(STAFF_MODEL).build());
    }

    /// Channel: an instant burst of healing for you and the players around you, and searing light for
    /// the undead. Heals through the regain event, so Healer of Imladris boosts it.
    private static void channel(Player p) {
        World world = p.getWorld();
        world.spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 50, 3, 0.6, 3, 0.02);
        world.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.2f);
        mend(p);
        DamageSource sear = DamageSource.builder(DamageType.INDIRECT_MAGIC)
                .withCausingEntity(p).withDirectEntity(p).build();
        for (Entity near : p.getNearbyEntities(CHANNEL_RANGE, 4, CHANNEL_RANGE)) {
            if (near instanceof Player ally) {
                mend(ally);
            } else if (near instanceof LivingEntity living && Powers.UNDEAD.contains(living.getType())) {
                living.damage(6.0, sear);
            }
        }
    }

    private static void mend(Player target) {
        if (target.isDead()) return;
        target.heal(CHANNEL_AMOUNT, EntityRegainHealthEvent.RegainReason.MAGIC);
        target.getWorld().spawnParticle(Particle.HEART, target.getLocation().add(0, 1.8, 0), 3, 0.3, 0.2, 0.3, 0);
    }
}
