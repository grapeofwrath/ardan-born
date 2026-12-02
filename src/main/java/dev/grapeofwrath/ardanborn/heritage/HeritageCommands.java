package dev.grapeofwrath.ardanborn.heritage;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.grapeofwrath.ardanborn.heritage.powers.hobbit.BagginsPocket;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/// `/heritage` (also `/ardanborn heritage`) and `/pocket`.
///
/// - `/heritage`: your own heritage and its powers.
/// - `/heritage info <player>`, `choose <player>`, `set <player> <layer> <heritage|none>`, `give-mirror <player>`: for
///   admins (`ardanborn.heritage`).
/// - `/pocket`: opens Baggins' Pocket.
public final class HeritageCommands {
    private static final String ADMIN = "ardanborn.heritage";

    private HeritageCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> heritage(String name) {
        return Commands.literal(name)
                .executes(ctx -> {
                    if (!(ctx.getSource().getExecutor() instanceof Player player)) {
                        ctx.getSource().getSender().sendMessage(Component.text("Usage: /heritage info <player>", NamedTextColor.RED));
                        return 0;
                    }
                    describe(ctx.getSource().getSender(), player);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("info")
                        .requires(s -> s.getSender().hasPermission(ADMIN))
                        .then(Commands.argument("player", ArgumentTypes.player()).executes(ctx -> {
                            describe(ctx.getSource().getSender(), target(ctx));
                            return Command.SINGLE_SUCCESS;
                        })))
                .then(Commands.literal("choose")
                        .requires(s -> s.getSender().hasPermission(ADMIN))
                        .then(Commands.argument("player", ArgumentTypes.player()).executes(ctx -> {
                            Player player = target(ctx);
                            if (HeritageScreen.choosing(player)) {
                                ctx.getSource().getSender().sendMessage(Component.text(player.getName() + " is already choosing.", NamedTextColor.RED));
                                return 0;
                            }
                            HeritageScreen.openAll(player, null, true);
                            ctx.getSource().getSender().sendMessage(Component.text("Opened the heritage screen for " + player.getName() + ".", NamedTextColor.GRAY));
                            return Command.SINGLE_SUCCESS;
                        })))
                .then(Commands.literal("set")
                        .requires(s -> s.getSender().hasPermission(ADMIN))
                        .then(Commands.argument("player", ArgumentTypes.player())
                                .then(Commands.argument("layer", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            for (Layer layer : Layer.values()) {
                                                if (layer.id().startsWith(builder.getRemainingLowerCase())) builder.suggest(layer.id());
                                            }
                                            return builder.buildFuture();
                                        })
                                        .then(Commands.argument("heritage", StringArgumentType.word())
                                                .suggests((ctx, builder) -> {
                                                    Layer layer = Layer.byId(StringArgumentType.getString(ctx, "layer"));
                                                    if (layer == null) return builder.buildFuture();
                                                    if ("none".startsWith(builder.getRemainingLowerCase())) builder.suggest("none");
                                                    for (Heritage heritage : Heritages.of(layer)) {
                                                        if (heritage.id().startsWith(builder.getRemainingLowerCase())) builder.suggest(heritage.id());
                                                    }
                                                    return builder.buildFuture();
                                                })
                                                .executes(HeritageCommands::set)))))
                .then(Commands.literal("give-mirror")
                        .requires(s -> s.getSender().hasPermission(ADMIN))
                        .then(Commands.argument("player", ArgumentTypes.player()).executes(ctx -> {
                            Player player = target(ctx);
                            player.give(List.of(MirrorOfGaladriel.create()));
                            ctx.getSource().getSender().sendMessage(Component.text("Gave the Mirror of Galadriel to " + player.getName() + ".", NamedTextColor.GRAY));
                            return Command.SINGLE_SUCCESS;
                        })));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> pocket() {
        return Commands.literal("pocket").executes(ctx -> {
            if (!(ctx.getSource().getExecutor() instanceof Player player)) return 0;
            if (!BagginsPocket.open(player)) {
                player.sendMessage(Component.text("You have no such pocket.", NamedTextColor.GRAY));
                return 0;
            }
            return Command.SINGLE_SUCCESS;
        });
    }

    private static Player target(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return ctx.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(ctx.getSource()).getFirst();
    }

    private static int set(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSender sender = ctx.getSource().getSender();
        Player player = target(ctx);
        Layer layer = Layer.byId(StringArgumentType.getString(ctx, "layer"));
        String name = StringArgumentType.getString(ctx, "heritage").toLowerCase(Locale.ROOT);
        Heritage heritage = Heritages.byId(name);
        if (layer == null) {
            sender.sendMessage(Component.text("No layer by that name: use ancestry, class or size.", NamedTextColor.RED));
            return 0;
        }
        boolean clear = name.equals("none");
        if (!clear && (heritage == null || heritage.layer() != layer || !heritage.enabled())) {
            sender.sendMessage(Component.text("No " + layer.id() + " by that name.", NamedTextColor.RED));
            return 0;
        }
        Map<Layer, @Nullable String> choice = new EnumMap<>(Layer.class);
        choice.put(layer, clear ? null : heritage.id());
        HeritageScreen.close(player);
        PlayerData.choose(player.getUniqueId(), choice);
        PowerRegistry.refresh(player);
        sender.sendMessage(Component.text(player.getName() + "'s " + layer.id() + " is now "
                + (clear ? "unchosen" : heritage.name()) + ".", NamedTextColor.GRAY));
        return Command.SINGLE_SUCCESS;
    }

    private static void describe(CommandSender sender, Player player) {
        Map<Layer, Heritage> heritages = PlayerHeritage.heritagesOf(player.getUniqueId());
        sender.sendMessage(Component.text("Heritage of " + player.getName(), NamedTextColor.GOLD));
        for (Layer layer : PlayerHeritage.enabledLayers()) {
            Heritage heritage = heritages.get(layer);
            sender.sendMessage(Component.text(layer.title() + ": ", NamedTextColor.GRAY)
                    .append(Component.text(heritage == null ? "not yet chosen" : heritage.name(),
                            heritage == null ? NamedTextColor.RED : NamedTextColor.WHITE)));
        }
        List<Power> powers = PowerRegistry.of(player);
        if (powers.isEmpty()) return;
        Component list = Component.text("Powers: ", NamedTextColor.GRAY);
        for (int i = 0; i < powers.size(); i++) {
            Power power = powers.get(i);
            if (i > 0) list = list.append(Component.text(", ", NamedTextColor.GRAY));
            list = list.append(Component.text(power.title(), NamedTextColor.WHITE)
                    .hoverEvent(Component.text(power.description())));
        }
        sender.sendMessage(list);
    }
}
