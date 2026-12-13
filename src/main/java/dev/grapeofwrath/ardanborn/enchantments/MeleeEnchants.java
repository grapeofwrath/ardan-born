package dev.grapeofwrath.ardanborn.enchantments;

import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/// Thirst, Fell Blow, Giant-slayer, Waylay, Tripping and Plunder: the enchantments of the melee weapon in the main hand.
public final class MeleeEnchants implements Listener {
    private static final long FELL_WINDOW_MS = 3_000;
    private static final int FELL_MAX_STACKS = 3;

    private record Streak(UUID target, long at, int stacks) {}

    private final Map<UUID, Streak> streaks = new HashMap<>();

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        Player player = Effects.meleeAttacker(event);
        if (player == null || !(event.getEntity() instanceof LivingEntity target)) return;
        var weapon = player.getInventory().getItemInMainHand();
        double bonus = 0;

        int fell = CustomEnchant.FELL_BLOW.on(weapon);
        if (fell > 0) {
            long now = System.currentTimeMillis();
            Streak last = streaks.get(player.getUniqueId());
            int stacks = last != null && last.target().equals(target.getUniqueId()) && now - last.at() <= FELL_WINDOW_MS
                    ? Math.min(last.stacks() + 1, FELL_MAX_STACKS) : 0;
            streaks.put(player.getUniqueId(), new Streak(target.getUniqueId(), now, stacks));
            bonus += Math.min(0.04 * fell * stacks, 0.60);
        }

        int giant = CustomEnchant.GIANT_SLAYER.on(weapon);
        if (giant > 0 && Effects.maxHealth(target) > Effects.maxHealth(player)) {
            bonus += Math.min(0.05 * giant, 0.75);
        }

        int waylay = CustomEnchant.WAYLAY.on(weapon);
        if (waylay > 0 && fromBehind(player, target)) {
            boolean unaware = target instanceof Mob mob && mob.getTarget() != player;
            bonus += unaware ? Math.min(0.14 * waylay, 1.0) : Math.min(0.07 * waylay, 0.50);
            target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 1, 0), 12, 0.3, 0.4, 0.3, 0.1);
        }

        if (bonus > 0) event.setDamage(event.getDamage() * (1 + bonus));

        int tripping = CustomEnchant.TRIPPING.on(weapon);
        if (tripping > 0 && ThreadLocalRandom.current().nextDouble() < Math.min(0.08 * tripping, 0.50)) {
            Hold.hold(target, 20);
            target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 0.2, 0), 8, 0.3, 0.1, 0.3, 0);
            target.getWorld().playSound(target.getLocation(), Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.8f, 0.7f);
        }
    }

    /// Whether the attacker faces the same way as the target, within 60 degrees: a blow to its back.
    private static boolean fromBehind(Player attacker, LivingEntity target) {
        Vector a = attacker.getLocation().getDirection().setY(0);
        Vector t = target.getLocation().getDirection().setY(0);
        if (a.lengthSquared() == 0 || t.lengthSquared() == 0) return false;
        return a.normalize().dot(t.normalize()) > 0.5;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onThirst(EntityDamageByEntityEvent event) {
        Player player = Effects.meleeAttacker(event);
        if (player == null) return;
        int thirst = CustomEnchant.THIRST.held(player);
        if (thirst > 0) Effects.heal(player, event.getFinalDamage() * Math.min(0.04 * thirst, 0.40));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null || event.getEntity() instanceof Player) return;
        int plunder = CustomEnchant.PLUNDER.held(killer);
        if (plunder > 0 && event.getDroppedExp() > 0) {
            event.setDroppedExp((int) Math.round(event.getDroppedExp() * (1 + Math.min(0.25 * plunder, 2.0))));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        streaks.remove(event.getPlayer().getUniqueId());
    }
}
