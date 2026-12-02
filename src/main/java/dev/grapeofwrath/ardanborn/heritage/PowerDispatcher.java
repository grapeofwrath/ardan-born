package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;

/// Routes Bukkit events to powers. Each kind of event is registered with Bukkit once per priority, and handed
/// only to the handlers of powers that the player in it has.
final class PowerDispatcher implements Listener {
    private record Slot(Class<? extends Event> type, EventPriority priority, boolean ignoreCancelled) {}

    private interface Entry {
        void run(Event event);
    }

    private final Plugin plugin;
    private final Map<Slot, List<Entry>> slots = new HashMap<>();

    PowerDispatcher(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Collects a power's handlers. Call [#register] once all are collected. */
    void collect(Power power) {
        power.hooks(new Hooks() {
            @Override
            public <E extends Event> void on(Class<E> type, EventPriority priority, boolean ignoreCancelled,
                                             Function<? super E, @Nullable Player> who,
                                             BiConsumer<Player, ? super E> handler) {
                add(new Slot(type, priority, ignoreCancelled), event -> {
                    if (!type.isInstance(event)) return;
                    E typed = type.cast(event);
                    Player player = who.apply(typed);
                    if (player != null && PowerRegistry.has(player, power.id())) guarded(power, () -> handler.accept(player, typed));
                });
            }

            @Override
            public <E extends Event> void always(Class<E> type, EventPriority priority, boolean ignoreCancelled,
                                                 Consumer<? super E> handler) {
                add(new Slot(type, priority, ignoreCancelled), event -> {
                    if (type.isInstance(event)) guarded(power, () -> handler.accept(type.cast(event)));
                });
            }
        });
    }

    private void add(Slot slot, Entry entry) {
        slots.computeIfAbsent(slot, _ -> new ArrayList<>()).add(entry);
    }

    /// Bukkit hands an event's subclasses to the handlers of its parent too (EntityDamageByEntityEvent to
    /// EntityDamageEvent's), so each entry checks the type itself.
    void register() {
        slots.forEach((slot, entries) -> plugin.getServer().getPluginManager().registerEvent(
                slot.type(), this, slot.priority(),
                (_, event) -> entries.forEach(entry -> entry.run(event)),
                plugin, slot.ignoreCancelled()));
    }

    private void guarded(Power power, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Power " + power.id() + " failed", e);
        }
    }
}
