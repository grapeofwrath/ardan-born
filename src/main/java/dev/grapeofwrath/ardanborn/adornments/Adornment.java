package dev.grapeofwrath.ardanborn.adornments;

import dev.grapeofwrath.ardanborn.armor.CustomItems;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.ItemLore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/// The adornments: relics worn on the brow, at the neck, on the back or as a belt, or carried as a token. The same
/// for every people.
/// The [#id()] is stored on items, so never rename a constant once released.
public enum Adornment {
    DIADEM_OF_ELWING(Slot.CIRCLET, "Diadem of Elwing", TextColor.color(0xF2F6FF), Material.FEATHER,
            "She bore the Silmaril upon her brow, in the likeness of a white bird.",
            List.of("Under the open night sky you", "go swiftly, and fall lightly")),
    WINGED_CROWN(Slot.CIRCLET, "Winged Crown", TextColor.color(0xD8DEE6), Material.IRON_NUGGET,
            "Wings of the sea-birds, for the kings who came over the sea.",
            List.of("The Enemy's men suffer", "more at your hand")),
    CIRCLET_OF_IDRIL(Slot.CIRCLET, "Circlet of Idril", TextColor.color(0x9AD6D0), Material.ECHO_SHARD,
            "Her heart foreboded a treachery that she could not see.",
            List.of("Foes that come upon you", "unseen are shown to you")),
    CIRCLET_OF_GALADRIEL(Slot.CIRCLET, "Circlet of Galadriel", TextColor.color(0xF5E6A8), Material.GLOWSTONE_DUST,
            "Wise she was in the lore of waters and of draughts.",
            List.of("The draughts you drink", "last the longer")),
    CROWN_OF_DURIN(Slot.CIRCLET, "Crown of Durin", TextColor.color(0x8FA3B8), Material.RAW_IRON,
            "Its stars are seen still in Mirrormere, though Durin is long gone.",
            List.of("Beneath the earth, monsters", "wound you less")),
    CIRCLET_OF_ARWEN(Slot.CIRCLET, "Circlet of Arwen", TextColor.color(0xDCE6FF), Material.PRISMARINE_CRYSTALS,
            "The Evenstar, fairest of the last of her people.",
            List.of("When you wake from sleep", "you are guarded awhile")),
    CIRCLET_OF_FEANOR(Slot.CIRCLET, "Circlet of Fëanor", TextColor.color(0xF07A3A), Material.BLAZE_POWDER,
            "Greatest of the smiths of the Noldor, and the proudest.",
            List.of("The anvil asks less of you")),
    CIRCLET_OF_THEODEN(Slot.CIRCLET, "Circlet of Théoden", TextColor.color(0xD9A441), Material.GOLDEN_HELMET,
            "He rode to the Pelennor, though his years were many.",
            List.of("When foes press hard upon", "you, you stand the firmer")),
    WHITE_GEM_OF_ARWEN(Slot.NECKLACE, "White Gem of Arwen", TextColor.color(0xEAF2FF), Material.QUARTZ,
            "Given in pity, against the memory of fear.",
            List.of("Darkness, Blindness and Weakness", "are sooner lifted from you",
                    "Beneath it the Shadow of a worn", "ring grows more slowly")),
    EMERALDS_OF_GIRION(Slot.NECKLACE, "Emeralds of Girion", TextColor.color(0x3FD06A), Material.EMERALD,
            "Green as grass, and a lord's ransom in Dale.",
            List.of("Villagers ask less of you", "At times emerald ore yields you more")),
    QUIVER_OF_LEGOLAS(Slot.BACK, "Quiver of Legolas", TextColor.color(0xA8D08A), Material.SPECTRAL_ARROW,
            "It came out of Lórien, and seldom was it empty.",
            List.of("Your arrows fly more swiftly", "At times an arrow is not spent")),
    SAMS_PACK(Slot.BACK, "Sam's Pack", TextColor.color(0xC99B62), Material.BROWN_BUNDLE,
            "Heavy with pots and pans, and borne gladly.",
            List.of("Food sustains you longer", "At times cooked food is not used up")),
    BELT_OF_BOROMIR(Slot.BELT, "Golden Belt of Boromir", TextColor.color(0xF0C24B), Material.GOLD_INGOT,
            "The Lady's gift to the son of Gondor.",
            List.of("When you are sorely hurt, you", "take less damage")),
    SHEATH_BELT_OF_ANDURIL(Slot.BELT, "Sheath-belt of Andúril", TextColor.color(0xCFE0F0), Material.LEAD,
            "The blade that is drawn from it shall not be stained.",
            List.of("Often your sword takes no wear")),
    NAUGLAMIR(Slot.NECKLACE, "Nauglamír", TextColor.color(0xE8C25A), Material.RAW_GOLD,
            "Light upon its wearer as a strand of flax.",
            List.of("Deep beneath the world", "you delve more swiftly")),
    ELESSAR(Slot.NECKLACE, "Elessar", TextColor.color(0x5BD47F), Material.GREEN_DYE,
            "Through it the withered was made fair again.",
            List.of("Your hurts heal more swiftly")),
    LEAF_BROOCH_OF_LORIEN(Slot.NECKLACE, "Leaf-brooch of Lórien", TextColor.color(0xB7D98B), Material.LILY_PAD,
            "Green and silver, a leaf of the mallorn.",
            List.of("You hunger more slowly")),
    BLACK_ARROW_OF_BARD(Slot.BACK, "Black Arrow of Bard", TextColor.color(0x8C8C9C), Material.ARROW,
            "It came from the forges of the King under the Mountain.",
            List.of("Your arrows bite deeper into", "the great and dreadful")),
    CLOAK_OF_TUOR(Slot.BACK, "Cloak of Tuor", TextColor.color(0x5A9BE0), Material.BLUE_BANNER,
            "Left at Vinyamar for the messenger of Ulmo.",
            List.of("You swim more swiftly, and", "your breath lasts longer")),
    GREY_CLOAK_OF_MITHRANDIR(Slot.BACK, "Grey Cloak of Mithrandir", TextColor.color(0xB8B8C0), Material.GRAY_BANNER,
            "Grey as the dusk, and the fire did not consume it.",
            List.of("Flame is sooner quenched upon", "you, and burns you less")),
    GIRDLE_OF_MELIAN(Slot.BELT, "Girdle of Melian", TextColor.color(0xD9D2F5), Material.IRON_CHAIN,
            "None could pass it against her will.",
            List.of("No foul thing comes out of", "the darkness near you")),
    BARROW_BLADE_SHEATH(Slot.BELT, "Barrow-blade Sheath", TextColor.color(0xC0D4C8), Material.IRON_SWORD,
            "Wound about with spells for the bane of Mordor.",
            List.of("The servants of the Enemy wound", "you less often, and suffer", "more at your hand")),
    BURGLARS_POUCH(Slot.BELT, "Burglar's Pouch", TextColor.color(0xD9B44A), Material.YELLOW_BUNDLE,
            "A burglar should always have something put by.",
            List.of("At times the slain yield", "a little more")),
    DRAGON_SCALE_OF_SMAUG(Slot.NECKLACE, "Dragon-scale of Smaug", TextColor.color(0xA84A3A), Material.NETHERITE_SCRAP,
            "Shed in the dark of Erebor, and harder than iron.",
            List.of("The blast and the burst", "harm you less")),
    GEMS_OF_EREGION(Slot.NECKLACE, "Gems of Eregion", TextColor.color(0xB98CE6), Material.AMETHYST_SHARD,
            "Wrought in Ost-in-Edhil when its smiths were at their height.",
            List.of("What you learn, you learn", "more fully")),
    TORC_OF_EORL(Slot.NECKLACE, "Torc of Eorl", TextColor.color(0xE8B24A), Material.GOLD_NUGGET,
            "The pledge of the first king of the Mark to his steeds.",
            List.of("The horse beneath you runs", "the swifter, and is healed")),
    ELVEN_CLOAK_OF_LORIEN(Slot.BACK, "Elven Cloak of Lórien", TextColor.color(0x7FA86B), Material.GREEN_BANNER,
            "Leaf and branch, water and stone: it takes the hue of the place.",
            List.of("While you go softly, foes", "far off do not mark you")),
    OAKENSHIELD(Slot.BACK, "Oakenshield", TextColor.color(0x9A7A4A), Material.SHIELD,
            "The oak bough that Thorin took up at Azanulbizar.",
            List.of("Shafts and darts wound you", "less, and you stand firmer")),
    HORN_OF_BOROMIR(Slot.BACK, "Horn of Boromir", TextColor.color(0xE6DCC8), Material.NAUTILUS_SHELL,
            "Blown in need, it is heard in Gondor.",
            List.of("When you are near to death it", "sounds, and those about you", "are made swift and strong")),
    BELT_OF_GOLDBERRY(Slot.BELT, "Belt of Goldberry", TextColor.color(0x6FA8DC), Material.BLUE_ORCHID,
            "A girdle of flag-lilies, set with forget-me-nots.",
            List.of("In water and in rain", "your hurts are healed")),
    TOOL_BELT_OF_TELCHAR(Slot.BELT, "Tool-belt of Telchar", TextColor.color(0xA9A9B4), Material.IRON_INGOT,
            "Of the smith of Nogrod, who forged Narsil.",
            List.of("Often your tools take no wear")),
    POUCH_OF_LONGBOTTOM_LEAF(Slot.BELT, "Pouch of Longbottom Leaf", TextColor.color(0x7C9A4A), Material.GREEN_BUNDLE,
            "The finest weed in the Southfarthing.",
            List.of("At times your harvest", "yields a little more")),
    STAR_GLASS_OF_EARENDIL(Slot.TOKEN, "Star-glass of Eärendil", TextColor.color(0xEAF6FF), Material.EXPERIENCE_BOTTLE,
            "The light of the star of Eärendil, held in a glass.",
            List.of("Spiders shrink from you,", "and wound you less")),
    BOX_OF_LORIEN_EARTH(Slot.TOKEN, "Box of Lórien Earth", TextColor.color(0xB08A5A), Material.BARREL,
            "A little earth of the orchard, and a silver nut.",
            List.of("The trees you plant grow swiftly,", "and bone meal is not always spent")),
    KEY_OF_THRAIN(Slot.TOKEN, "Key of Thráin", TextColor.color(0xB0A27A), Material.TRIAL_KEY,
            "Given into the hand of Gandalf in the pits of Dol Guldur.",
            List.of("At times a vault yields", "you a second reward")),
    BROOCH_OF_BOMBADIL(Slot.TOKEN, "Brooch of Bombadil", TextColor.color(0x3B6FD6), Material.LAPIS_LAZULI,
            "Blue as the sky, and taken from the hoard of the barrow.",
            List.of("Webs hold you less, and thorn", "and frost have no hold on you")),
    ACORN_OF_FANGORN(Slot.TOKEN, "Acorn of Fangorn", TextColor.color(0x8B5A2B), Material.COCOA_BEANS,
            "From the deep places of the old forest, where the Ents walk.",
            List.of("Leaves yield saplings and", "apples more often")),
    FERRY_BELL_OF_BUCKLEBURY(Slot.TOKEN, "Ferry-bell of Bucklebury", TextColor.color(0xD9B84A), Material.BELL,
            "Rung on the Brandywine, when the ferry crossed by night.",
            List.of("Fish come sooner to the line", "you cast from a boat")),
    HONEY_POT_OF_BEORN(Slot.TOKEN, "Honey-pot of Beorn", TextColor.color(0xF2B636), Material.HONEY_BOTTLE,
            "From the hives of Beorn, whose bees were as big as hornets.",
            List.of("Honey, cake and pie", "feed you the more")),
    KEY_OF_BAG_END(Slot.TOKEN, "Key of Bag End", TextColor.color(0x4E8A3A), Material.TRIPWIRE_HOOK,
            "The key of a round green door under the Hill.",
            List.of("Death takes but half of", "what you have learned"));

    public enum Slot {
        CIRCLET("Circlet"), NECKLACE("Necklace"), BACK("Back"), BELT("Belt"), TOKEN("Token");

        private final String label;

        Slot(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Slot slot;
    private final String displayName;
    private final TextColor color;
    private final Material look;
    private final String flavor;
    private final List<String> powers;

    Adornment(Slot slot, String displayName, TextColor color, Material look, String flavor, List<String> powers) {
        this.slot = slot;
        this.displayName = displayName;
        this.color = color;
        this.look = look;
        this.flavor = flavor;
        this.powers = powers;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Slot slot() {
        return slot;
    }

    public String displayName() {
        return displayName;
    }

    public ItemStack create() {
        // Nautilus shells do nothing of their own when used, burned or brewed.
        ItemStack item = ItemStack.of(Material.NAUTILUS_SHELL);
        item.setData(DataComponentTypes.ITEM_MODEL, look.getKey());
        item.setData(DataComponentTypes.ITEM_NAME, Component.text(displayName, color));
        item.setData(DataComponentTypes.RARITY, ItemRarity.EPIC);
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, CustomModelData.customModelData().addString(id()).build());
        ItemLore.Builder lore = ItemLore.lore()
                .addLine(Component.text(flavor, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, true))
                .addLine(Component.empty());
        for (String line : powers) lore.addLine(plain(line, NamedTextColor.BLUE));
        lore.addLine(Component.empty()).addLine(plain("Adornment: " + slot.label(), NamedTextColor.DARK_PURPLE));
        item.setData(DataComponentTypes.LORE, lore.build());
        CustomItems.tag(item, id());
        return item;
    }

    private static Component plain(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    /** The adornment an item is, or null. */
    public static @Nullable Adornment of(@Nullable ItemStack item) {
        String id = CustomItems.idOf(item);
        if (id == null) return null;
        for (Adornment adornment : values()) if (adornment.id().equals(id)) return adornment;
        return null;
    }

    /** `/ardanborn give` ids. */
    public static Map<String, Supplier<ItemStack>> giveableItems() {
        Map<String, Supplier<ItemStack>> items = new LinkedHashMap<>();
        for (Adornment adornment : values()) items.put(adornment.id(), adornment::create);
        return items;
    }
}
