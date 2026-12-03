package dev.grapeofwrath.ardanborn.items;

import dev.grapeofwrath.ardanborn.Keys;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/// Allies called for a little while by an item (the wolves of the Red Arrow, the Shades of Erech). They are
/// never saved, so a chunk unloading or a restart sends them away; they go when their time is up, and leave
/// nothing behind.
public final class Summons implements Listener {
    public static final NamespacedKey SUMMONED = Keys.key("summoned");

    private Summons() {}

    public static void register(Plugin plugin) {
        Bukkit.getPluginManager().registerEvents(new Summons(), plugin);
    }

    /** Marks an entity as summoned, to depart after the given ticks. */
    public static void bind(Entity entity, long ticks) {
        entity.getPersistentDataContainer().set(SUMMONED, PersistentDataType.BOOLEAN, true);
        entity.setPersistent(false);
        entity.getScheduler().runDelayed(Effects.plugin(), _ -> depart(entity), null, ticks);
    }

    public static boolean isSummoned(Entity entity) {
        return entity.getPersistentDataContainer().has(SUMMONED);
    }

    private static void depart(Entity entity) {
        if (!entity.isValid()) return;
        entity.getWorld().spawnParticle(Particle.CLOUD, entity.getLocation().add(0, 0.5, 0), 12, 0.3, 0.4, 0.3, 0.02);
        entity.remove();
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (!isSummoned(event.getEntity())) return;
        event.getDrops().clear();
        event.setDroppedExp(0);
    }
}
