package dev.grapeofwrath.ardanborn.enchantments;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Boss;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/// Holds a creature where it stands for a while: it can't walk, fly or jump, though it may still strike. Used by
/// Tripping and Pinning. Bosses are never held.
final class Hold {
    private static final NamespacedKey KEY = Keys.key("enchant_hold");
    private static final Attribute[] HELD = {Attribute.MOVEMENT_SPEED, Attribute.FLYING_SPEED, Attribute.JUMP_STRENGTH};
    private static final Map<UUID, Long> UNTIL = new HashMap<>();

    private Hold() {}

    static void hold(LivingEntity target, int ticks) {
        if (target instanceof Boss || target.isDead() || ticks <= 0) return;
        long until = target.getWorld().getGameTime() + ticks;
        Long current = UNTIL.get(target.getUniqueId());
        if (current != null && current >= until) return;
        UNTIL.put(target.getUniqueId(), until);
        for (Attribute attribute : HELD) {
            AttributeInstance instance = target.getAttribute(attribute);
            if (instance == null || instance.getModifier(KEY) != null) continue;
            instance.addTransientModifier(new AttributeModifier(KEY, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
        Vector velocity = target.getVelocity();
        target.setVelocity(new Vector(0, Math.min(velocity.getY(), 0), 0));
        UUID id = target.getUniqueId();
        target.getScheduler().runDelayed(Effects.plugin(), _ -> release(target, until), () -> UNTIL.remove(id), ticks);
    }

    private static void release(LivingEntity target, long until) {
        Long current = UNTIL.get(target.getUniqueId());
        if (current == null || current != until) return; // held again for longer since
        UNTIL.remove(target.getUniqueId());
        for (Attribute attribute : HELD) {
            AttributeInstance instance = target.getAttribute(attribute);
            if (instance != null) instance.removeModifier(KEY);
        }
    }
}
