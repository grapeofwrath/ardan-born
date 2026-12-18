package dev.grapeofwrath.ardanborn.weapons;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.adornments.AdornmentPack;
import dev.grapeofwrath.ardanborn.armor.ArmorSet;
import dev.grapeofwrath.ardanborn.armor.ArmorSets;
import dev.grapeofwrath.ardanborn.armor.ArmorTier;
import dev.grapeofwrath.ardanborn.armor.CustomArmor;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/// The race items menu: pressing swap hands with a template in the main hand shows that template's family (the
/// template, its armor, weapon and tool), which of them the player has made, and how each is made.
///
/// The overview is a dialog of buttons, each with the item's icon; each button opens a locked chest view with the
/// recipe laid out in slots. With the resource pack ([AdornmentPack]) the chest is drawn like a crafting or
/// smithing table; without it, panes and the table itself show the way.
public final class RaceItemsMenu implements Listener {
    private static final ClickCallback.Options ONCE = ClickCallback.Options.builder()
            .uses(1).lifetime(Duration.ofMinutes(30)).build();
    private static final List<EquipmentSlot> ARMOR =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final Key ITEMS = Key.key("minecraft", "items");
    private static final Key BLOCKS = Key.key("minecraft", "blocks");
    private static final Key SCREEN_FONT = Key.key(Keys.NAMESPACE, "screen");
    private static final Key LOW_FONT = Key.key(Keys.NAMESPACE, "low");
    private static final TextColor TITLE = TextColor.color(0x404040);
    /// Item looks with no flat sprite of their own (a banner) or only an untinted one (a lily pad).
    private static final Map<String, String> STAND_INS = Map.of(
            "green_banner", "flower_banner_pattern",
            "lily_pad", "leaf_litter");

    private final Plugin plugin;

    private RaceItemsMenu(Plugin plugin) {
        this.plugin = plugin;
    }

    public static void register(Plugin plugin) {
        Bukkit.getPluginManager().registerEvents(new RaceItemsMenu(plugin), plugin);
    }

    // ------------------------------------------------------------------ the family's items

    /// One entry of the menu: its button's label, icon and tooltip, the item it shows, and how it is made.
    private record Entry(Component label, String sprite, List<Component> tip, ItemStack shown, Recipe recipe) {}

    /// How an entry is made: crafted (the template) or joined to bases at a smithing table.
    private sealed interface Recipe permits Crafted, Smithed {}

    private record Crafted(@Nullable ShapedRecipe recipe, ItemStack result) implements Recipe {}

    /// One smithing row per base: template + base -> result.
    private record Smithed(ItemStack template, List<ItemStack> bases, List<ItemStack> results) implements Recipe {}

    private static Component nameOf(ItemStack item) {
        Component name = item.getData(DataComponentTypes.ITEM_NAME);
        return name == null ? Component.translatable(item.getType().translationKey()) : name;
    }

    private static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }

    /// The sprite path of an item model or material, e.g. `item/raw_gold`.
    private static String sprite(String model) {
        return "item/" + STAND_INS.getOrDefault(model, model);
    }

    private static @Nullable Entry templateEntry(RaceFamily family) {
        ItemStack template = family.template();
        if (template.isEmpty()) return null;
        Key model = template.getData(DataComponentTypes.ITEM_MODEL);
        String look = model == null ? template.getType().getKey().value() : model.value();
        return new Entry(nameOf(template), sprite(look), templateTip(template), template,
                new Crafted(templateRecipe(family), template));
    }

    /// The template's crafting recipe, found among our recipes by its result.
    private static @Nullable ShapedRecipe templateRecipe(RaceFamily family) {
        ToolUpgrade weapon = family.weaponItem();
        if (weapon == null) return null;
        for (NamespacedKey key : ArmorSets.recipes()) {
            if (Bukkit.getRecipe(key) instanceof ShapedRecipe shaped && weapon.isTemplate(shaped.getResult())) {
                return shaped;
            }
        }
        return null;
    }

    private static List<Entry> armorEntries(RaceFamily family) {
        ArmorSet set = family.set();
        if (set == null) return List.of();
        ItemStack template = family.template();
        List<Entry> entries = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR) {
            List<ItemStack> bases = new ArrayList<>();
            List<ItemStack> results = new ArrayList<>();
            for (ArmorTier tier : ArmorTier.values()) {
                ItemStack base = ItemStack.of(tier.material(slot));
                bases.add(base);
                results.add(CustomArmor.apply(base.clone(), set));
            }
            // The diamond piece's sprite, whatever the set's base (a leather or turtle one would look odd).
            entries.add(new Entry(Component.text(ArmorTier.pieceName(slot)),
                    sprite(ArmorTier.DIAMOND.material(slot).getKey().value()), armorTip(set, slot), results.getFirst(),
                    new Smithed(template, bases, results)));
        }
        return entries;
    }

    private static @Nullable Entry upgradeEntry(RaceFamily family, @Nullable ToolUpgrade upgrade) {
        if (upgrade == null || !ItemPower.enabled(upgrade.id())) return null;
        List<ItemStack> bases = new ArrayList<>();
        List<ItemStack> results = new ArrayList<>();
        for (Material material : upgrade.baseMaterials()) {
            ItemStack base = ItemStack.of(material);
            bases.add(base);
            results.add(upgrade.upgrade(base.clone()));
        }
        if (results.isEmpty()) return null;
        return new Entry(nameOf(results.getFirst()), sprite(upgrade.baseMaterials().getFirst().getKey().value()),
                itemTip(family, upgrade.id(), results.getFirst()), results.getFirst(),
                new Smithed(family.template(), bases, results));
    }

    // ------------------------------------------------------------------ tooltips

    /// A template's tooltip: how it is used, the lore after its flavor, as one sentence.
    private static List<Component> templateTip(ItemStack template) {
        ItemLore lore = template.getData(DataComponentTypes.LORE);
        if (lore == null) return List.of();
        StringBuilder text = new StringBuilder();
        boolean usage = false;
        for (Component line : lore.lines()) {
            String plain = plain(line);
            if (plain.isBlank()) usage = true;
            else if (usage) text.append(text.isEmpty() ? "" : " ").append(plain);
        }
        return text.isEmpty() ? List.of() : List.of(Component.text(text.toString(), NamedTextColor.WHITE));
    }

    /// An armor piece's tooltip: its effect and the full set's, each named and told in brief.
    private static List<Component> armorTip(ArmorSet set, EquipmentSlot slot) {
        List<Component> lines = new ArrayList<>();
        set.pieceEffect(slot).ifPresent(effect -> lines.add(brief("", effect.name(), Briefs.armor(effect.id()))));
        set.fullSetBonus().ifPresent(effect -> lines.add(brief("Full set · ", effect.name(), Briefs.armor(effect.id()))));
        return lines;
    }

    private static Component brief(String prefix, String name, @Nullable String text) {
        Component line = Component.text(prefix + name, NamedTextColor.GOLD);
        return text == null ? line : line.append(Component.text(": " + text, NamedTextColor.WHITE));
    }

    /// A weapon's or tool's tooltip: what it does for anyone, and what more for its own people. Falls back to the
    /// item's lore if it has no brief.
    private static List<Component> itemTip(RaceFamily family, String id, ItemStack shown) {
        Briefs.Item brief = Briefs.item(id);
        if (brief == null) {
            ItemLore lore = shown.getData(DataComponentTypes.LORE);
            return lore == null ? List.of() : lore.lines();
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.text(brief.anyone(), NamedTextColor.WHITE));
        if (brief.own() != null) {
            lines.add(Component.text(family.plural() + ": ", NamedTextColor.GOLD)
                    .append(Component.text(brief.own(), NamedTextColor.WHITE)));
        }
        return lines;
    }

    // ------------------------------------------------------------------ made or not

    private static boolean has(Player player, Predicate<ItemStack> test) {
        for (ItemStack item : player.getInventory().getContents()) if (item != null && test.test(item)) return true;
        for (ItemStack item : player.getEnderChest().getContents()) if (item != null && test.test(item)) return true;
        return false;
    }

    private static boolean madeArmor(Player player, ArmorSet set, EquipmentSlot slot) {
        return has(player, item -> {
            ArmorSet of = CustomArmor.setOf(item);
            return of != null && of.id().equals(set.id()) && ArmorTier.slotOf(item) == slot;
        });
    }

    // ------------------------------------------------------------------ the dialog

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        RaceFamily family = RaceFamily.ofTemplate(player.getInventory().getItemInMainHand());
        if (family == null) return;
        event.setCancelled(true);
        overview(player, family);
    }

    private void overview(Player player, RaceFamily family) {
        List<ActionButton> buttons = new ArrayList<>();
        Entry template = templateEntry(family);
        if (template != null) buttons.add(button(player, family, template, null));

        ArmorSet set = family.set();
        List<Entry> armor = armorEntries(family);
        for (int i = 0; set != null && i < armor.size(); i++) {
            buttons.add(button(player, family, armor.get(i), madeArmor(player, set, ARMOR.get(i))));
        }
        for (ToolUpgrade upgrade : new ToolUpgrade[]{family.weaponItem(), family.toolItem()}) {
            Entry entry = upgradeEntry(family, upgrade);
            if (entry != null) buttons.add(button(player, family, entry, has(player, upgrade::is)));
        }

        ActionButton done = ActionButton.builder(Component.text("Done")).width(150).build();
        Component title = template == null ? Component.text("Race items", NamedTextColor.GOLD) : nameOf(template.shown());
        List<DialogBody> body = List.of(DialogBody.plainMessage(
                Component.text("Heirlooms of the " + family.plural(), NamedTextColor.GRAY).decorate(TextDecoration.ITALIC)));
        player.showDialog(Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(title)
                        .canCloseWithEscape(true)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(body)
                        .build())
                .type(DialogType.multiAction(buttons).columns(2).exitAction(done).build())));
    }

    /// An entry's button: its icon, label and made mark (none if `made` is null); hovering shows its effects.
    private ActionButton button(Player player, RaceFamily family, Entry entry, @Nullable Boolean made) {
        Component label = Component.object(ObjectContents.sprite(ITEMS, Key.key(entry.sprite())))
                .append(Component.text(" ")).append(entry.label());
        if (made != null) {
            label = label.append(Component.text("  ")).append(made
                    ? Component.text("✔", NamedTextColor.GREEN) : Component.text("·", NamedTextColor.GRAY));
        }
        ActionButton.Builder builder = ActionButton.builder(label).width(150);
        if (!entry.tip().isEmpty()) builder.tooltip(Component.join(JoinConfiguration.newlines(), entry.tip()));
        return builder
                .action(DialogAction.customClick((_, audience) -> {
                    if (audience instanceof Player p) p.getScheduler().run(plugin, _ -> recipe(p, family, entry), null);
                }, ONCE))
                .build();
    }

    // ------------------------------------------------------------------ the recipe view

    private static final class View implements InventoryHolder {
        final RaceFamily family;
        final int back;
        final Inventory inventory;

        View(RaceFamily family, int rows, int back, Component title) {
            this.family = family;
            this.back = back;
            this.inventory = Bukkit.createInventory(this, 9 * rows, title);
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    private void recipe(Player player, RaceFamily family, Entry entry) {
        View view = AdornmentPack.loaded(player) ? drawn(family, entry) : plain(family, entry);
        player.openInventory(view.inventory);
    }

    /// With the pack: a 5-row chest drawn like the station, its name and the item's under a header strip.
    private static View drawn(RaceFamily family, Entry entry) {
        boolean crafted = entry.recipe() instanceof Crafted;
        int rows = entry.recipe() instanceof Smithed smithed ? Math.min(smithed.bases().size(), 2) : 3;
        String background = crafted ? "" : rows == 1 ? "" : "";
        String station = crafted ? "Crafting Table" : "Smithing Table";
        // Siblings, not children, so that no part takes on another's font or color.
        Component title = Component.textOfChildren(
                Component.text("" + background + "", NamedTextColor.WHITE).font(SCREEN_FONT),
                crafted ? Component.object(ObjectContents.sprite(BLOCKS, Key.key("block/crafting_table_top")))
                        : Component.object(ObjectContents.sprite(ITEMS, Key.key("item/netherite_upgrade_smithing_template"))),
                Component.text(" " + station, TITLE),
                Component.text(back(width(" " + station) + SPRITE_ADVANCE), NamedTextColor.WHITE).font(SCREEN_FONT),
                Component.text(plain(nameOf(entry.shown())), TITLE).font(LOW_FONT));
        View view = new View(family, 5, 36, title);
        Inventory inventory = view.inventory;
        switch (entry.recipe()) {
            case Crafted c -> {
                if (c.recipe() != null) drawGrid(inventory, c.recipe(), 1);
                inventory.setItem(24, c.result());
            }
            case Smithed s -> {
                for (int i = 0; i < rows; i++) {
                    int row = 9 * (i + 1);
                    inventory.setItem(row + 1, s.template());
                    inventory.setItem(row + 2, s.bases().get(i));
                    inventory.setItem(row + 6, s.results().get(i));
                }
            }
        }
        ItemStack back = ItemStack.of(Material.PAPER);
        back.setData(DataComponentTypes.ITEM_MODEL, Keys.key("empty"));
        back.setData(DataComponentTypes.ITEM_NAME, Component.text("Back"));
        inventory.setItem(view.back, back);
        return view;
    }

    /// Without the pack: a 4-row chest with panes around the recipe and the station in the arrow's place.
    private static View plain(RaceFamily family, Entry entry) {
        View view = new View(family, 4, 27, nameOf(entry.shown()));
        Inventory inventory = view.inventory;
        ItemStack pane = ItemStack.of(Material.GRAY_STAINED_GLASS_PANE);
        pane.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().hideTooltip(true));
        for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, pane);
        switch (entry.recipe()) {
            case Crafted c -> {
                for (int i = 0; i < 27; i += 9) for (int col = 1; col <= 3; col++) inventory.setItem(i + col, null);
                if (c.recipe() != null) drawGrid(inventory, c.recipe(), 0);
                inventory.setItem(13, named(Material.CRAFTING_TABLE, "Made at a Crafting Table", NamedTextColor.GRAY));
                inventory.setItem(14, c.result());
            }
            case Smithed s -> {
                for (int i = 0; i < s.bases().size() && i < 2; i++) {
                    int row = 9 * (i + 1);
                    inventory.setItem(row + 1, s.template());
                    inventory.setItem(row + 2, s.bases().get(i));
                    inventory.setItem(row + 4, named(Material.SMITHING_TABLE, "Made at a Smithing Table", NamedTextColor.GRAY));
                    inventory.setItem(row + 5, s.results().get(i));
                }
            }
        }
        inventory.setItem(view.back, named(Material.ARROW, "Back", NamedTextColor.RED));
        return view;
    }

    /// The template's 3x3 recipe in columns 1 to 3, from the given row down.
    private static void drawGrid(Inventory inventory, ShapedRecipe recipe, int top) {
        String[] shape = recipe.getShape();
        Map<Character, RecipeChoice> choices = recipe.getChoiceMap();
        for (int r = 0; r < shape.length && r < 3; r++) {
            for (int c = 0; c < shape[r].length() && c < 3; c++) {
                ItemStack shown = shown(choices.get(shape[r].charAt(c)));
                if (shown != null) inventory.setItem(9 * (top + r) + 1 + c, shown);
            }
        }
    }

    /// An ingredient as an item: the first it accepts, with a line saying others work too.
    private static @Nullable ItemStack shown(@Nullable RecipeChoice choice) {
        List<ItemStack> options = switch (choice) {
            case RecipeChoice.MaterialChoice materials -> materials.getChoices().stream().map(ItemStack::of).toList();
            case RecipeChoice.ExactChoice exact -> exact.getChoices();
            case null, default -> List.of();
        };
        if (options.isEmpty()) return null;
        ItemStack item = options.getFirst().clone();
        if (options.size() > 1) {
            item.setData(DataComponentTypes.LORE, ItemLore.lore().addLine(Component.text("Or another of its kind.",
                    NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, true)).build());
        }
        return item;
    }

    private static ItemStack named(Material material, String name, NamedTextColor color) {
        ItemStack item = ItemStack.of(material);
        item.setData(DataComponentTypes.ITEM_NAME, Component.text(name, color));
        return item;
    }

    // ------------------------------------------------------------------ title spacing

    /// How far a sprite in a title moves the text on (measured in game).
    private static final int SPRITE_ADVANCE = 5;

    /// The width of text in the vanilla font (ASCII only, which is all the fixed header text uses).
    private static int width(String text) {
        int width = 0;
        for (char c : text.toCharArray()) {
            width += switch (c) {
                case ' ' -> 4;
                case 'i', '.', ':', '!', '\'', '|' -> 2;
                case 'l' -> 3;
                case 't', 'I', '[', ']' -> 4;
                case 'f', 'k', '<', '>', '(', ')', '{', '}' -> 5;
                default -> 6;
            };
        }
        return width;
    }

    /// Characters of the pack's screen font that step back this many pixels ( is 1,  2 ...  128).
    private static String back(int pixels) {
        StringBuilder text = new StringBuilder();
        for (int bit = 7; bit >= 0; bit--) {
            if ((pixels & (1 << bit)) != 0) text.append((char) (0xE010 + bit));
        }
        return text.toString();
    }

    // ------------------------------------------------------------------ the guard

    /// Nothing moves while the view is open, in it or in the player's own inventory below.
    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof View view)) return;
        event.setCancelled(true);
        if (event.getRawSlot() == view.back && event.getWhoClicked() instanceof Player player) {
            player.getScheduler().run(plugin, _ -> {
                player.closeInventory();
                overview(player, view.family);
            }, null);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof View) event.setCancelled(true);
    }
}
