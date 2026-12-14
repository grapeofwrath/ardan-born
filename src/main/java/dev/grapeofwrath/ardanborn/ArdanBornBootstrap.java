package dev.grapeofwrath.ardanborn;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.grapeofwrath.ardanborn.adornments.Adornment;
import dev.grapeofwrath.ardanborn.items.lore.LoreItems;
import dev.grapeofwrath.ardanborn.items.lore.Silmaril;
import dev.grapeofwrath.ardanborn.afflictions.Athelas;
import dev.grapeofwrath.ardanborn.armor.ArmorSets;
import dev.grapeofwrath.ardanborn.heritage.HeritageCommands;
import dev.grapeofwrath.ardanborn.heritage.MirrorOfGaladriel;
import dev.grapeofwrath.ardanborn.items.rings.RingType;
import dev.grapeofwrath.ardanborn.items.rings.Rings;
import dev.grapeofwrath.ardanborn.weapons.ToolUpgrades;
import dev.grapeofwrath.ardanborn.weapons.runes.Runes;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Level;

/// Runs before the server finishes starting. Use for commands, registry edits and datapack discovery.
public final class ArdanBornBootstrap implements PluginBootstrap {

    @Override
    public void bootstrap(BootstrapContext context) {
        String version = context.getPluginMeta().getVersion();
        dev.grapeofwrath.ardanborn.enchantments.EnchantRegistration.register(context);

        context.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            LiteralCommandNode<CommandSourceStack> root = Commands.literal("ardanborn")
                    .executes(ctx -> {
                        ctx.getSource().getSender()
                                .sendRichMessage("<gold>ArdanBorn</gold> <gray>v" + version);
                        return Command.SINGLE_SUCCESS;
                    })
                    .then(reloadCommand())
                    .then(giveCommand())
                    .then(modelsCommand())
                    .then(ringCommand())
                    .then(cooldownsCommand())
                    .then(HeritageCommands.heritage("heritage"))
                    .build();
            event.registrar().register(root, "ArdanBorn version and admin commands");
            event.registrar().register(HeritageCommands.heritage("heritage").build(),
                    "Your heritage: ancestry, class and size");
            event.registrar().register(HeritageCommands.pocket().build(), "Open Baggins' Pocket");
        });
    }

    /// `/ardanborn reload`: applies an edited config.yml without a restart.
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> reloadCommand() {
        return Commands.literal("reload")
                .requires(source -> source.getSender().hasPermission("ardanborn.reload"))
                .executes(ctx -> {
                    var sender = ctx.getSource().getSender();
                    try {
                        JavaPlugin.getPlugin(ArdanBorn.class).reloadSettings();
                    } catch (InvalidConfigurationException e) {
                        sender.sendMessage(Component.text("config.yml is not valid YAML, so nothing was changed. "
                                + "Fix it and reload again:\n" + e.getMessage(), NamedTextColor.RED));
                        return 0;
                    } catch (IOException | RuntimeException e) {
                        JavaPlugin.getPlugin(ArdanBorn.class).getLogger().log(Level.SEVERE, "Could not reload config.yml", e);
                        sender.sendMessage(Component.text("Could not reload config.yml: " + e.getMessage(), NamedTextColor.RED));
                        return 0;
                    }
                    sender.sendMessage(Component.text("ArdanBorn config reloaded. Check the console for warnings.", NamedTextColor.GRAY));
                    return Command.SINGLE_SUCCESS;
                });
    }

    /// `/ardanborn give <targets> <item> [amount]`. Custom items are vanilla items with plugin data,
    /// so vanilla `/give` can't create them.
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> giveCommand() {
        return Commands.literal("give")
                .requires(source -> source.getSender().hasPermission("ardanborn.give"))
                .then(Commands.argument("targets", ArgumentTypes.players())
                        .then(Commands.argument("item", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    String typed = builder.getRemainingLowerCase();
                                    for (String id : giveableItems().keySet()) {
                                        if (id.startsWith(typed)) builder.suggest(id);
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> give(ctx, 1))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                                        .executes(ctx -> give(ctx, IntegerArgumentType.getInteger(ctx, "amount"))))));
    }

    /// `/ardanborn ring release <ring>`: sends a unique ring (or the Silmaril) back into the loot pool. Any copy still in
    /// the world crumbles. For a ring lost somewhere it can't be reached, now that `/kill` can't remove one.
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> ringCommand() {
        return Commands.literal("ring")
                .requires(source -> source.getSender().hasPermission("ardanborn.rings"))
                .then(Commands.literal("release")
                        .then(Commands.argument("ring", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    for (RingType type : RingType.values()) {
                                        if (type.unique() && type.id().startsWith(builder.getRemainingLowerCase())) {
                                            builder.suggest(type.id());
                                        }
                                    }
                                    if (Silmaril.ID.startsWith(builder.getRemainingLowerCase())) builder.suggest(Silmaril.ID);
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    var sender = ctx.getSource().getSender();
                                    String id = StringArgumentType.getString(ctx, "ring").toLowerCase(Locale.ROOT);
                                    if (id.equals(Silmaril.ID)) {
                                        Silmaril.release();
                                        sender.sendMessage(Component.text("The Silmaril is back in the loot pool. Any existing copy will crumble.", NamedTextColor.GRAY));
                                        return Command.SINGLE_SUCCESS;
                                    }
                                    RingType type = RingType.byId(id);
                                    if (type == null || !Rings.releaseByCommand(type)) {
                                        sender.sendMessage(Component.text("Not a unique ring: " + id, NamedTextColor.RED));
                                        return 0;
                                    }
                                    sender.sendMessage(Component.text(type.displayName()
                                            + " is back in the loot pool. Any existing copy will crumble.", NamedTextColor.GRAY));
                                    return Command.SINGLE_SUCCESS;
                                })));
    }

    /// `/ardanborn cooldowns <player> [clear]`: lists the ArdanBorn cooldowns a player is waiting on (powers,
    /// items, armor and adornments), or makes them all ready again.
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> cooldownsCommand() {
        return Commands.literal("cooldowns")
                .requires(source -> source.getSender().hasPermission("ardanborn.cooldowns"))
                .then(Commands.argument("player", ArgumentTypes.player())
                        .executes(ctx -> {
                            var sender = ctx.getSource().getSender();
                            org.bukkit.entity.Player player = ctx.getArgument("player",
                                    io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver.class)
                                    .resolve(ctx.getSource()).getFirst();
                            var lines = dev.grapeofwrath.ardanborn.heritage.Cooldown.active(player);
                            if (lines.isEmpty()) {
                                sender.sendMessage(Component.text(player.getName() + " has no cooldowns running.", NamedTextColor.GRAY));
                            } else {
                                sender.sendMessage(Component.text(player.getName() + "'s cooldowns:\n" + String.join("\n", lines), NamedTextColor.GRAY));
                            }
                            return Command.SINGLE_SUCCESS;
                        })
                        .then(Commands.literal("clear").executes(ctx -> {
                            org.bukkit.entity.Player player = ctx.getArgument("player",
                                    io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver.class)
                                    .resolve(ctx.getSource()).getFirst();
                            int n = dev.grapeofwrath.ardanborn.heritage.Cooldown.clearAll(player);
                            ctx.getSource().getSender().sendMessage(Component.text("Cleared " + n + " cooldown(s) of "
                                    + player.getName() + ".", NamedTextColor.GRAY));
                            return Command.SINGLE_SUCCESS;
                        })));
    }

    /// `/ardanborn models`: writes `item-models.json` to the plugin folder, listing every item with the vanilla
    /// model it shows and its `custom_model_data` strings, for those who make resource packs
    /// (`tools/pack/base` builds the base pack from it).
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> modelsCommand() {
        return Commands.literal("models")
                .requires(source -> source.getSender().hasPermission("ardanborn.give"))
                .executes(ctx -> {
                    var sender = ctx.getSource().getSender();
                    JavaPlugin plugin = JavaPlugin.getPlugin(ArdanBorn.class);
                    com.google.gson.JsonArray list = new com.google.gson.JsonArray();
                    for (var entry : giveableItems().entrySet()) {
                        // Making a unique ring or the Silmaril records it as in the world, so that it
                        // could no longer be found: those are described without being made.
                        RingType ring = RingType.byId(entry.getKey().replaceFirst("^ring_", ""));
                        ItemStack item;
                        if (entry.getKey().startsWith("ring_") && ring != null && ring.unique()) {
                            item = ItemStack.of(ring.look());
                            item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, io.papermc.paper.datacomponent.item
                                    .CustomModelData.customModelData().addString(entry.getKey()).build());
                        } else if (entry.getKey().equals(Silmaril.ID)) {
                            item = ItemStack.of(org.bukkit.Material.PRISMARINE_CRYSTALS);
                            item.setData(DataComponentTypes.ITEM_MODEL, org.bukkit.Material.END_CRYSTAL.getKey());
                            item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, io.papermc.paper.datacomponent.item
                                    .CustomModelData.customModelData().addString(Silmaril.ID).build());
                        } else {
                            item = entry.getValue().get();
                        }
                        var model = item.getData(DataComponentTypes.ITEM_MODEL);
                        var data = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
                        com.google.gson.JsonObject row = new com.google.gson.JsonObject();
                        row.addProperty("id", entry.getKey());
                        row.addProperty("item", item.getType().getKey().toString());
                        row.addProperty("model", (model != null ? model : item.getType().getKey()).toString());
                        com.google.gson.JsonArray strings = new com.google.gson.JsonArray();
                        if (data != null) data.strings().forEach(strings::add);
                        row.add("custom_model_data", strings);
                        var worn = item.getData(DataComponentTypes.EQUIPPABLE);
                        if (worn != null && worn.assetId() != null) row.addProperty("equipment", worn.assetId().toString());
                        list.add(row);
                    }
                    java.nio.file.Path out = plugin.getDataFolder().toPath().resolve("item-models.json");
                    try {
                        java.nio.file.Files.createDirectories(out.getParent());
                        java.nio.file.Files.writeString(out,
                                new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(list));
                    } catch (IOException e) {
                        sender.sendMessage(Component.text("Could not write " + out + ": " + e.getMessage(), NamedTextColor.RED));
                        return 0;
                    }
                    sender.sendMessage(Component.text("Wrote " + list.size() + " items to " + out, NamedTextColor.GRAY));
                    return Command.SINGLE_SUCCESS;
                });
    }

    /// Every plugin item obtainable by command: race templates, armor pieces, and tools and weapons.
    private static Map<String, Supplier<ItemStack>> giveableItems() {
        Map<String, Supplier<ItemStack>> items = new LinkedHashMap<>(ArmorSets.giveableItems());
        items.putAll(ToolUpgrades.giveableItems());
        items.putAll(Runes.giveableItems());
        items.putAll(Rings.giveableItems());
        items.putAll(Adornment.giveableItems());
        items.putAll(LoreItems.giveableItems());
        items.put(Athelas.ID, Athelas::create);
        items.put(MirrorOfGaladriel.ID, MirrorOfGaladriel::create);
        return items;
    }

    private static int give(CommandContext<CommandSourceStack> ctx, int amount) throws CommandSyntaxException {
        var sender = ctx.getSource().getSender();
        String id = StringArgumentType.getString(ctx, "item").toLowerCase(Locale.ROOT);
        Supplier<ItemStack> factory = giveableItems().get(id);
        if (factory == null) {
            sender.sendMessage(Component.text("Unknown ArdanBorn item: " + id, NamedTextColor.RED));
            return 0;
        }

        List<Player> targets = ctx.getArgument("targets", PlayerSelectorArgumentResolver.class)
                .resolve(ctx.getSource());
        if (targets.isEmpty()) {
            sender.sendMessage(Component.text("No player was found", NamedTextColor.RED));
            return 0;
        }
        ItemStack sample = factory.get();
        for (Player player : targets) {
            List<ItemStack> items = new ArrayList<>();
            int maxStack = sample.getMaxStackSize();
            for (int left = amount; left > 0; left -= maxStack) {
                ItemStack stack = factory.get();
                stack.setAmount(Math.min(left, maxStack));
                items.add(stack);
            }
            // Drops whatever doesn't fit at the player's feet.
            player.give(items);
        }

        Component name = sample.getData(DataComponentTypes.ITEM_NAME);
        Component itemName = name != null ? name : Component.text(id);
        Component who = targets.size() == 1
                ? Component.text(targets.getFirst().getName())
                : Component.text(targets.size() + " players");
        sender.sendMessage(Component.text("Gave " + amount + " ", NamedTextColor.GRAY)
                .append(itemName).append(Component.text(" to ", NamedTextColor.GRAY)).append(who));
        return targets.size();
    }
}
