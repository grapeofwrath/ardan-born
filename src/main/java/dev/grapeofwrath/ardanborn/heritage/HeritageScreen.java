package dev.grapeofwrath.ardanborn.heritage;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Predicate;

/// The screens where a player chooses their heritage: a hub showing their Ancestry, Class and Size, a list for
/// each layer, and a page for each heritage.
///
/// The screens can't be closed with Escape: a player leaves them only by confirming, or (when they came by the
/// Mirror of Galadriel) by keeping the heritage they have. While they are open, and for a little after,
/// [Protection] keeps the player from harm.
public final class HeritageScreen {
    private static final ClickCallback.Options ONCE = ClickCallback.Options.builder()
            .uses(1).lifetime(Duration.ofMinutes(30)).build();
    private static final NamedTextColor GOLD = NamedTextColor.GOLD;
    private static final NamedTextColor MUTED = NamedTextColor.GRAY;

    /// What a player has picked so far, before confirming.
    private static final class Session {
        final Map<Layer, Heritage> picked = new EnumMap<>(Layer.class);
        /** The layers they may change this time. */
        final Set<Layer> open;
        /** Asked just before saving; false refuses, e.g. if the Mirror is gone from their hand. */
        final @Nullable Predicate<Player> beforeConfirm;
        /** Whether they may leave without choosing, keeping what they have. */
        final boolean cancellable;
        @Nullable Component notice;

        Session(Set<Layer> open, @Nullable Predicate<Player> beforeConfirm, boolean cancellable) {
            this.open = open;
            this.beforeConfirm = beforeConfirm;
            this.cancellable = cancellable;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static @Nullable Plugin plugin;

    private HeritageScreen() {}

    public static void start(Plugin owner) {
        plugin = owner;
    }

    public static boolean choosing(Player player) {
        return SESSIONS.containsKey(player.getUniqueId());
    }

    /// Opens the hub with only the layers that must still be chosen (or were lost) open. Nothing happens if
    /// there are none. Layers with a default the player has never chosen for themselves (Size, at first
    /// join) are opened too, so the default can be changed rather than only taken.
    public static void openRequired(Player player) {
        UUID id = player.getUniqueId();
        Set<Layer> open = PlayerHeritage.missing(id);
        open.addAll(PlayerHeritage.lost(id));
        if (open.isEmpty()) {
            Protection.end(player);
            return;
        }
        for (Layer layer : PlayerHeritage.enabledLayers()) {
            if (PlayerData.chosen(id, layer) == null) open.add(layer);
        }
        open(player, open, null, false);
    }

    /// Opens the hub with every layer that is on open to change: the Mirror of Galadriel, or an admin.
    /// `beforeConfirm` is asked just before the new heritage is saved, and may refuse it.
    public static void openAll(Player player, @Nullable Predicate<Player> beforeConfirm, boolean cancellable) {
        Set<Layer> open = PlayerHeritage.enabledLayers();
        if (open.isEmpty()) return;
        open(player, open, beforeConfirm, cancellable);
    }

    private static void open(Player player, Set<Layer> open, @Nullable Predicate<Player> beforeConfirm,
                             boolean cancellable) {
        Session session = new Session(open, beforeConfirm, cancellable);
        // Start from what counts now, so the hub shows it and a layer left alone keeps it.
        for (Layer layer : PlayerHeritage.enabledLayers()) {
            Heritage current = PlayerHeritage.heritageOf(player.getUniqueId(), layer);
            if (current != null) session.picked.put(layer, current);
        }
        SESSIONS.put(player.getUniqueId(), session);
        Protection.begin(player);
        hub(player);
    }

    /// Closes a player's screen without saving, e.g. when an admin sets their heritage instead.
    public static void close(Player player) {
        if (SESSIONS.remove(player.getUniqueId()) == null) return;
        player.closeDialog();
        Protection.end(player);
    }

    /// Drops a player's unfinished choosing, e.g. when they leave the server.
    static void forget(Player player) {
        SESSIONS.remove(player.getUniqueId());
    }

    // ------------------------------------------------------------------ hub

    private static void hub(Player player) {
        Session session = SESSIONS.get(player.getUniqueId());
        if (session == null) return;
        List<DialogBody> body = new ArrayList<>();
        if (session.notice != null) {
            body.add(DialogBody.plainMessage(session.notice));
            session.notice = null;
        }
        body.add(DialogBody.plainMessage(Component.text(
                "Choose whence you are come and what craft you follow. What you choose here shapes the powers that go with you.",
                MUTED)));

        List<ActionButton> buttons = new ArrayList<>();
        for (Layer layer : PlayerHeritage.enabledLayers()) {
            Heritage picked = session.picked.get(layer);
            Component label = Component.text(layer.title() + ": ", MUTED)
                    .append(picked == null ? Component.text("not yet chosen", NamedTextColor.RED)
                            : Component.text(picked.name(), GOLD));
            if (session.open.contains(layer)) {
                buttons.add(button(label, Component.text("Change your " + layer.id()), 200, p -> list(p, layer)));
            } else {
                buttons.add(button(label, Component.text("This is not yours to change now."), 200, HeritageScreen::hub));
            }
        }
        buttons.add(button(Component.text("Confirm", NamedTextColor.GREEN),
                Component.text("Take up this heritage"), 200, HeritageScreen::confirm));
        ActionButton exit = session.cancellable
                ? button(Component.text("Keep my heritage"), Component.text("Leave all as it was"), 200,
                        HeritageScreen::cancel)
                : null;
        show(player, "Heritage", body, buttons, exit, 1);
    }

    private static void confirm(Player player) {
        Session session = SESSIONS.get(player.getUniqueId());
        if (session == null) return;
        for (Layer layer : PlayerHeritage.enabledLayers()) {
            if (session.picked.get(layer) == null && PlayerHeritage.defaultOf(layer) == null) {
                session.notice = Component.text("You must first choose your " + layer.id() + ".", NamedTextColor.RED);
                hub(player);
                return;
            }
        }
        // Someone else may have taken the last place in the meantime.
        for (Heritage heritage : session.picked.values()) {
            if (session.open.contains(heritage.layer()) && full(heritage, player)) {
                session.notice = Component.text(heritage.name() + " has no room for another. Choose again.",
                        NamedTextColor.RED);
                session.picked.remove(heritage.layer());
                hub(player);
                return;
            }
        }
        if (session.beforeConfirm != null && !session.beforeConfirm.test(player)) {
            cancel(player);
            return;
        }
        Map<Layer, @Nullable String> choices = new EnumMap<>(Layer.class);
        for (Layer layer : session.open) {
            Heritage heritage = session.picked.get(layer);
            choices.put(layer, heritage == null ? null : heritage.id());
        }
        SESSIONS.remove(player.getUniqueId());
        PlayerData.choose(player.getUniqueId(), choices);
        PowerRegistry.refresh(player);
        StringBuilder summary = new StringBuilder();
        for (Heritage heritage : PlayerHeritage.heritagesOf(player.getUniqueId()).values()) {
            if (!summary.isEmpty()) summary.append(", ");
            summary.append(heritage.name());
        }
        Component set = Component.text("Your heritage is set: " + summary + ".", GOLD);
        player.sendMessage(set);
        farewell(player, set);
    }

    private static void cancel(Player player) {
        SESSIONS.remove(player.getUniqueId());
        farewell(player, Component.text("You keep the heritage that you have.", MUTED));
    }

    /// The last screen, which closes when its button is pressed. A screen that waits for the server can't be
    /// closed from the server, so the choosing has to end on one that doesn't. The player is still kept from
    /// harm until they leave it, and for a little after.
    private static void farewell(Player player, Component message) {
        ActionButton onward = ActionButton.builder(Component.text("Go forth")).width(200)
                .action(DialogAction.customClick((_, audience) -> {
                    if (audience instanceof Player p) p.getScheduler().run(plugin, _ -> Protection.end(p), null);
                }, ONCE))
                .build();
        player.showDialog(Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(Component.text("Heritage", GOLD))
                        .canCloseWithEscape(false)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(List.of(DialogBody.plainMessage(message)))
                        .build())
                .type(DialogType.notice(onward))));
    }

    // ------------------------------------------------------------------ a layer's list

    private static void list(Player player, Layer layer) {
        if (!SESSIONS.containsKey(player.getUniqueId())) return;
        List<ActionButton> buttons = new ArrayList<>();
        for (Heritage heritage : Heritages.of(layer)) {
            boolean full = full(heritage, player);
            Component label = full ? Component.text(heritage.name() + " (full)", MUTED) : Component.text(heritage.name());
            buttons.add(button(label, Component.text(heritage.description()), 150, p -> page(p, heritage)));
        }
        buttons.add(button(Component.text("Let fate decide", NamedTextColor.LIGHT_PURPLE).decorate(TextDecoration.ITALIC),
                Component.text("Take whatever " + layer.id() + " falls to you"), 150, p -> fate(p, layer)));
        show(player, layer.title(), List.of(), buttons,
                button(Component.text("Back"), null, 150, HeritageScreen::hub), 2);
    }

    private static void fate(Player player, Layer layer) {
        Session session = SESSIONS.get(player.getUniqueId());
        if (session == null) return;
        List<Heritage> open = Heritages.of(layer).stream().filter(o -> !full(o, player)).toList();
        if (open.isEmpty()) {
            session.notice = Component.text("Fate has nothing to give: every " + layer.id() + " is full.", NamedTextColor.RED);
        } else {
            Heritage heritage = open.get(ThreadLocalRandom.current().nextInt(open.size()));
            session.picked.put(layer, heritage);
            session.notice = Component.text("Fate has chosen: " + heritage.name() + ".", NamedTextColor.LIGHT_PURPLE);
        }
        hub(player);
    }

    // ------------------------------------------------------------------ a heritage's page

    private static void page(Player player, Heritage heritage) {
        if (!SESSIONS.containsKey(player.getUniqueId())) return;
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogBody.item(ItemStack.of(heritage.icon()))
                .description(DialogBody.plainMessage(Component.text(heritage.description())))
                .showTooltip(false).build());
        for (String id : heritage.powers()) {
            Power power = PowerRegistry.byId(id);
            if (power == null) continue;
            body.add(DialogBody.plainMessage(Component.text(power.title(), GOLD)
                    .append(Component.text(" · " + power.description(), NamedTextColor.WHITE))));
        }
        if (heritage.powers().isEmpty()) body.add(DialogBody.plainMessage(Component.text("No powers.", MUTED)));
        List<ActionButton> buttons = new ArrayList<>();
        if (full(heritage, player)) {
            body.add(DialogBody.plainMessage(Component.text("There is no room for another " + heritage.name() + ".",
                    NamedTextColor.RED)));
        } else {
            buttons.add(button(Component.text("Choose " + heritage.name(), NamedTextColor.GREEN), null, 200, p -> {
                Session session = SESSIONS.get(p.getUniqueId());
                if (session == null) return;
                session.picked.put(heritage.layer(), heritage);
                hub(p);
            }));
        }
        show(player, heritage.name(), body, buttons,
                button(Component.text("Back"), null, 200, p -> list(p, heritage.layer())), 1);
    }

    // ------------------------------------------------------------------ building

    /// Whether a heritage has its fill of players, not counting this one.
    private static boolean full(Heritage heritage, Player player) {
        return heritage.maxPlayers() >= 0 && PlayerData.countOf(heritage.id(), player.getUniqueId()) >= heritage.maxPlayers();
    }

    private static ActionButton button(Component label, @Nullable Component tooltip, int width, Consumer<Player> then) {
        ActionButton.Builder builder = ActionButton.builder(label).width(width)
                .action(DialogAction.customClick((_, audience) -> {
                    if (audience instanceof Player p) p.getScheduler().run(plugin, _ -> then.accept(p), null);
                }, ONCE));
        if (tooltip != null) builder.tooltip(tooltip);
        return builder.build();
    }

    private static void show(Player player, String title, List<DialogBody> body, List<ActionButton> buttons,
                             @Nullable ActionButton exit, int columns) {
        Dialog dialog = Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(Component.text(title, GOLD))
                        .canCloseWithEscape(false)
                        .afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
                        .body(body)
                        .build())
                .type(buttons.isEmpty() && exit != null ? DialogType.notice(exit)
                        : exit == null ? DialogType.multiAction(buttons).columns(columns).build()
                        : DialogType.multiAction(buttons).columns(columns).exitAction(exit).build()));
        player.showDialog(dialog);
    }
}
