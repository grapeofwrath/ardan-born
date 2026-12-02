package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.entity.Player;

/// A power of an ancestry, class or size.
///
/// A power never registers listeners of its own. It declares its event handlers in [#hooks], and the
/// [PowerDispatcher] calls them only for the players who have it. [#tick] runs once a second for each player who has
/// it; [#gain] and [#lose] run when a player comes to have it or stops having it (choosing, joining, quitting), and
/// are where a power adds and removes its own attribute modifiers.
public interface Power {
    /** The id that heritage files list, e.g. `gift_of_men`. Never rename one once released. */
    String id();

    String title();

    String description();

    default void hooks(Hooks hooks) {}

    default void tick(Player player) {}

    default void gain(Player player) {}

    default void lose(Player player) {}

    /// After [#lose], when the player gives the power up by changing their heritage (not by leaving the server):
    /// for what must not be lost with it, like the items in Baggins' Pocket.
    default void forsake(Player player) {}
}
