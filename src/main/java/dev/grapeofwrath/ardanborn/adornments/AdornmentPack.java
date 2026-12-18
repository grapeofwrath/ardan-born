package dev.grapeofwrath.ardanborn.adornments;

import dev.grapeofwrath.ardanborn.heritage.JoinFlow;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.net.URI;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

/// The optional resource pack of the adornments and race items screens, offered to each player as they join.
///
/// The zip is published with the docs (docs/static/pack) and also lies in the jar, only so that its hash can be
/// worked out. Never change a published zip: give it a new name, since older versions still ask for it.
public final class AdornmentPack implements Listener {
    private static final String FILE = "adornments-3.zip";
    private static final String URL = "https://grapeofwrath.github.io/ardan-born/pack/" + FILE;
    private static final UUID ID = UUID.fromString("5d0c7a52-3f0e-4e0b-9a6c-2b8f4a1d6e01");
    private static final Set<UUID> LOADED = new HashSet<>();
    private static @Nullable ResourcePackInfo info;

    /** Whether the player's client has loaded the pack. */
    public static boolean loaded(Player player) {
        return LOADED.contains(player.getUniqueId());
    }

    /** Works out the pack to offer, or none if the config turns it off. */
    public static void load(JavaPlugin plugin) {
        info = null;
        if (!plugin.getConfig().getBoolean("adornments.resource-pack", true)) return;
        // Only for playtests, before the pack is published.
        String url = System.getProperty("ardanborn.pack-url", URL);
        try (InputStream in = plugin.getResource("pack/" + FILE)) {
            if (in == null) throw new IllegalStateException("pack/" + FILE + " is missing from the jar");
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(in.readAllBytes()));
            info = ResourcePackInfo.resourcePackInfo(ID, URI.create(url), hash);
        } catch (Exception e) {
            plugin.getLogger().warning("No resource pack for the adornments screen: " + e);
        }
    }

    /** Offers the pack, if there is one to offer. Returns whether it was offered. */
    public static boolean send(Player player) {
        if (info == null) return false;
        player.sendResourcePacks(ResourcePackRequest.resourcePackRequest()
                .packs(info)
                .required(false)
                .prompt(Component.text("The look of the adornments and race items screens. Without it they are plain, and work the same."))
                .build());
        return true;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onStatus(PlayerResourcePackStatusEvent event) {
        if (!ID.equals(event.getID())) return;
        Player player = event.getPlayer();
        if (event.getStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) LOADED.add(player.getUniqueId());
        else LOADED.remove(player.getUniqueId());
        // Accepted and downloaded come before the end: wait for loaded, declined or a failure.
        if (event.getStatus() == PlayerResourcePackStatusEvent.Status.ACCEPTED
                || event.getStatus() == PlayerResourcePackStatusEvent.Status.DOWNLOADED) return;
        JoinFlow.packAnswered(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        LOADED.remove(event.getPlayer().getUniqueId());
    }
}
