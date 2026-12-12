package dev.grapeofwrath.ardanborn.armor.effects;

import dev.grapeofwrath.ardanborn.armor.ArmorTier;
import dev.grapeofwrath.ardanborn.armor.PieceEffect;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/// Helmet: no darkness clouds your eyes. The Noldor's gaze marks the foe they strike in melee, which glows.
public final class UncloudedEffect extends PieceEffect implements Listener {
    private static final int GLOW_TICKS = 80;

    public UncloudedEffect(String setId) {
        super("unclouded", "Unclouded", setId, EquipmentSlot.HEAD, PlayerHeritage.NOLDOR);
    }

    @Override
    protected List<String> lines() {
        return List.of("Blindness and Darkness touch you not", "Noldor: your gaze marks the foe you strike");
    }

    @Override
    public void onEquip(Player player, ArmorTier tier) {
        player.removePotionEffect(PotionEffectType.BLINDNESS);
        player.removePotionEffect(PotionEffectType.DARKNESS);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEffect(EntityPotionEffectEvent event) {
        PotionEffect added = event.getNewEffect();
        if (added == null || !(event.getEntity() instanceof Player player)) return;
        PotionEffectType type = added.getType();
        if ((type == PotionEffectType.BLINDNESS || type == PotionEffectType.DARKNESS) && worn(player)) event.setCancelled(true);
    }

    /// A direct melee hit only: arrows and other projectiles have their own damager and do not mark.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player) || !(event.getEntity() instanceof LivingEntity target)) return;
        if (target == player || !worn(player) || !own(player)) return;
        Powers.effect(target, PotionEffectType.GLOWING, GLOW_TICKS, 0);
    }
}
