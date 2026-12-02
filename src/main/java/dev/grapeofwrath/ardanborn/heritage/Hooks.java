package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/// What a [Power] uses to declare its event handlers.
public interface Hooks {
    /// Runs `handler` when `who` finds a player in the event and that player has the power.
    <E extends Event> void on(Class<E> type, EventPriority priority, boolean ignoreCancelled,
                              Function<? super E, @Nullable Player> who, BiConsumer<Player, ? super E> handler);

    default <E extends Event> void on(Class<E> type, Function<? super E, @Nullable Player> who,
                                      BiConsumer<Player, ? super E> handler) {
        on(type, EventPriority.NORMAL, false, who, handler);
    }

    /// Ignores cancelled events.
    default <E extends Event> void onActive(Class<E> type, Function<? super E, @Nullable Player> who,
                                            BiConsumer<Player, ? super E> handler) {
        on(type, EventPriority.NORMAL, true, who, handler);
    }

    /// Runs for every such event, whoever has the power: for upkeep (cleaning up a summoned creature) and for
    /// powers that reach other players (Shield Wall), which check [PlayerHeritage#has] themselves.
    <E extends Event> void always(Class<E> type, EventPriority priority, boolean ignoreCancelled, Consumer<? super E> handler);

    default <E extends Event> void always(Class<E> type, Consumer<? super E> handler) {
        always(type, EventPriority.NORMAL, false, handler);
    }
}
