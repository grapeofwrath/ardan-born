package dev.grapeofwrath.ardanborn.heritage.powers.beastfriend;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.powers.defender.ShieldWall;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Beastfriend: Beren, Huan and the Eagles. */
public final class FriendOfBeasts extends BasePower {
    private static final Set<EntityType> BEASTS = EnumSet.of(
            EntityType.WOLF, EntityType.BEE, EntityType.POLAR_BEAR, EntityType.LLAMA,
            EntityType.TRADER_LLAMA, EntityType.PANDA, EntityType.GOAT);
    private static final long PULSE_MS = 10_000;
    private static final double HEAL = 2.0; // 1 heart
    private static final double PET_RANGE = 16.0;
    private final Map<UUID, Long> lastPulse = new HashMap<>();

    public FriendOfBeasts() {
        super("friend_of_beasts", "Friend of Beasts",
                "Wolves, bees, bears and their like do not set upon you unless you strike first. The animals you have tamed take half damage, and while they are near you they heal 1 heart every 10 seconds.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityDamageEvent.class,
                e -> e.getEntity() instanceof Tameable pet && pet.isTamed() && pet.getOwner() instanceof Player owner
                        ? owner : null,
                (_, e) -> {
                    if (!ShieldWall.IGNORED.contains(e.getCause())) e.setDamage(e.getDamage() * 0.5);
                });
        hooks.on(EntityTargetLivingEntityEvent.class, e -> e.getTarget() instanceof Player p ? p : null, (_, e) -> {
            if (!BEASTS.contains(e.getEntityType())) return;
            EntityTargetEvent.TargetReason reason = e.getReason();
            if (reason == EntityTargetEvent.TargetReason.TARGET_ATTACKED_ENTITY
                    || reason == EntityTargetEvent.TargetReason.CUSTOM) return;
            e.setCancelled(true);
        });
    }

    @Override
    public void tick(Player p) {
        long now = System.currentTimeMillis();
        Long last = lastPulse.get(p.getUniqueId());
        if (last != null && now - last < PULSE_MS) return;
        lastPulse.put(p.getUniqueId(), now);
        for (Entity near : p.getNearbyEntities(PET_RANGE, 8, PET_RANGE)) {
            if (!(near instanceof Tameable pet) || !pet.isTamed() || pet.isDead()) continue;
            if (!p.getUniqueId().equals(pet.getOwnerUniqueId())) continue;
            var attr = pet.getAttribute(Attribute.MAX_HEALTH);
            double max = attr == null ? pet.getHealth() : attr.getValue();
            if (pet.getHealth() >= max) continue;
            pet.heal(HEAL, EntityRegainHealthEvent.RegainReason.MAGIC);
            pet.getWorld().spawnParticle(Particle.HEART, pet.getLocation().add(0, pet.getHeight() + 0.3, 0),
                    2, 0.3, 0.2, 0.3, 0);
        }
    }

    @Override
    public void lose(Player player) {
        lastPulse.remove(player.getUniqueId());
    }
}
