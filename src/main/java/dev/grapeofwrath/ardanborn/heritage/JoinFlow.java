package dev.grapeofwrath.ardanborn.heritage;

import dev.grapeofwrath.ardanborn.adornments.AdornmentPack;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/// On joining: the resource pack is offered first, and once it is answered (or after 10 seconds) a player who
/// must still choose some part of their heritage is shown the hub. They are kept from harm while they wait.
public final class JoinFlow implements Listener {
    private static final long PACK_WAIT_TICKS = 200;

    private static final Set<UUID> WAITING = new HashSet<>();
    private final Plugin plugin;

    public JoinFlow(Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        boolean mustChoose = !PlayerHeritage.missing(player.getUniqueId()).isEmpty()
                || !PlayerHeritage.lost(player.getUniqueId()).isEmpty();
        // The item pack (required, while custom models are on) and the screen's pack are offered apart, so
        // that declining the screen's doesn't cost a player the items.
        dev.grapeofwrath.ardanborn.items.CustomModels.send(player);
        boolean packSent = AdornmentPack.send(player);
        if (!mustChoose) return;
        Protection.begin(player);
        if (!packSent) {
            // A tick later, so the client has finished joining.
            player.getScheduler().run(plugin, _ -> HeritageScreen.openRequired(player), null);
            return;
        }
        WAITING.add(player.getUniqueId());
        player.getScheduler().runDelayed(plugin, _ -> packAnswered(player), null, PACK_WAIT_TICKS);
    }

    /// The pack was loaded, declined or failed (or the wait is over): show the hub if it's still needed.
    public static void packAnswered(Player player) {
        if (!WAITING.remove(player.getUniqueId()) || !player.isOnline()) return;
        HeritageScreen.openRequired(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        WAITING.remove(event.getPlayer().getUniqueId());
    }
}
