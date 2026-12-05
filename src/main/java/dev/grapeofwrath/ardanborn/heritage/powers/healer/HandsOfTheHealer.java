package dev.grapeofwrath.ardanborn.heritage.powers.healer;

import dev.grapeofwrath.ardanborn.afflictions.MorgulWound;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Notices;
import dev.grapeofwrath.ardanborn.items.lore.HealingHerbs;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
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
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/// Healer: "the hands of the king are the hands of a healer". The hands do the work; [HealingHerbs] are what
/// they work with, and one is spent on each healing.
public final class HandsOfTheHealer extends BasePower {
    public static final String ID = "hands_of_the_healer";
    private final Cooldown others = Cooldown.forPower("Hands of the Healer");
    private final Cooldown channel = Cooldown.forPower("The healer's channel");
    /// The tick of each player's last herb click on another player.
    private static final Map<UUID, Integer> touched = new HashMap<>();
    private static final double CHANNEL_RANGE = 8;
    private static final double CHANNEL_AMOUNT = 6.0; // 3 hearts

    public HandsOfTheHealer() {
        super(ID, "Hands of the Healer",
                "The hands of the king are the hands of a healer, and yours have that gift. Hold Healing Herbs and right-click a player, and you grant Regeneration II for 8 seconds, cure Poison and Wither, and hold back a Morgul wound (15 seconds must pass ere you do so again, and 10 minutes for the same wound). Sneak and right-click, and you and players within 8 blocks are healed 3 hearts, and the undead nearby are seared (60 seconds). Each healing spends one herb.");
    }

    /// Whether this player clicked another player with herbs this tick or the last: the client reports such a
    /// click as a use of the item too, which mustn't also heal the Healer.
    public static boolean justTouched(Player p) {
        Integer tick = touched.get(p.getUniqueId());
        return tick != null && Bukkit.getCurrentTick() - tick <= 1;
    }

    @Override
    public void hooks(Hooks hooks) {
        // Sneaking is left to the channel.
        hooks.on(PlayerInteractEntityEvent.class, EventPriority.LOWEST, true,
                e -> e.getHand() == EquipmentSlot.HAND && e.getRightClicked() instanceof Player
                        && holdsHerbs(e.getPlayer()) ? e.getPlayer() : null,
                (p, e) -> {
                    touched.put(p.getUniqueId(), Bukkit.getCurrentTick());
                    if (p.isSneaking()) return;
                    e.setCancelled(true);
                    if (others.tryUse(p, 15_000)) {
                        heal(p, (Player) e.getRightClicked());
                        spend(p);
                    }
                });

        // A click with herbs doesn't mount a Great Eagle.
        hooks.always(EntityMountEvent.class, EventPriority.NORMAL, true, e -> {
            if (e.getMount() instanceof Player && e.getEntity() instanceof Player p && justTouched(p)) {
                e.setCancelled(true);
            }
        });

        hooks.always(PlayerQuitEvent.class, e -> touched.remove(e.getPlayer().getUniqueId()));

        hooks.on(PlayerInteractEvent.class,
                e -> e.getHand() == EquipmentSlot.HAND && Powers.isRightClick(e.getAction())
                        && e.getPlayer().isSneaking() && holdsHerbs(e.getPlayer()) ? e.getPlayer() : null,
                (p, e) -> {
                    e.setCancelled(true);
                    if (channel.tryUse(p, 60_000)) {
                        channel(p);
                        spend(p);
                    }
                });
    }

    private static boolean holdsHerbs(Player p) {
        return HealingHerbs.isHerbs(p.getInventory().getItemInMainHand());
    }

    private static void spend(Player p) {
        if (p.getGameMode() != GameMode.CREATIVE) p.getInventory().getItemInMainHand().subtract();
    }

    private static void heal(Player healer, Player target) {
        target.removePotionEffect(PotionEffectType.POISON);
        target.removePotionEffect(PotionEffectType.WITHER);
        if (MorgulWound.isWounded(target) && !MorgulWound.holdBack(target)) {
            Notices.actionBar(healer, Component.text("The wound will not yet heed your hands.", NamedTextColor.GRAY));
        }
        Powers.effect(target, PotionEffectType.REGENERATION, 160, 1);
        target.getWorld().spawnParticle(Particle.HEART, target.getLocation().add(0, 1.8, 0), 6, 0.3, 0.3, 0.3, 0);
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
