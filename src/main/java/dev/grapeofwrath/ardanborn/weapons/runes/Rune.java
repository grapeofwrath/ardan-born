package dev.grapeofwrath.ardanborn.weapons.runes;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/// The Cirth runes a Smith can inscribe onto weapons, tools and boots. Their effects live in [RuneEffects].
///
/// The [#id()] is stored on items, so never rename an enum constant once released.
public enum Rune {
    WESTERNESSE("Westernesse", TextColor.color(0xE8D9A8),
            "The undead take 30% more damage",
            Material.BONE, Material.GOLD_NUGGET, Fits.MELEE),
    WARNING("Warning", TextColor.color(0x6FB8FF),
            "It glows blue when monsters are near",
            Material.GLOW_INK_SAC, Material.LAPIS_LAZULI, Fits.MELEE),
    FROST("Frost", TextColor.color(0xBFEFFF),
            "Those it hits are slowed",
            Material.BLUE_ICE, Material.SNOWBALL, Fits.FROST),
    DELVING("Delving", TextColor.color(0xD9A066),
            "Iron, copper and gold ore yield ingots",
            Material.COAL, Material.RAW_IRON, Fits.PICKAXE),
    HARVEST("Harvest", TextColor.color(0xD8C15A),
            "Right-click a ripe crop: 3×3 is reaped and replanted",
            Material.WHEAT, Material.BONE_MEAL, Fits.HOE),
    VEIN("Vein", TextColor.color(0xC75B4A),
            "Sneak, and a whole ore vein is mined (up to 16)",
            Material.REDSTONE, Material.IRON_INGOT, Fits.PICKAXE),
    CLEAVING("Cleaving", TextColor.color(0xB0B8C0),
            "Foes clad in armor take 20% more damage",
            Material.FLINT, Material.IRON_NUGGET, Fits.AXE),
    BREADTH("Breadth", TextColor.color(0xB8956A),
            "Digs 3×3 in earth, sand and snow (sneak for one)",
            Material.CLAY_BALL, Material.GRAVEL, Fits.SHOVEL),
    ULMO("Ulmo", TextColor.color(0x3FA7B8),
            "Treasure comes up twice as often",
            Material.PRISMARINE_SHARD, Material.KELP, Fits.FISHING),
    SEEKING("Seeking", TextColor.color(0xA6E08A),
            "Arrows bend toward monsters near their path",
            Material.FEATHER, Material.SPIDER_EYE, Fits.BOW),
    AULE("Aulë", TextColor.color(0xE0A24A),
            "Mends itself slowly while you carry it",
            Material.GOLD_INGOT, Material.IRON_INGOT, Fits.ALL),
    ANOR("Anor", TextColor.color(0xF2B33D),
            "Cod and salmon come up cooked, and kelp dried",
            Material.CHARCOAL, Material.BLAZE_POWDER, Fits.FISHING),
    ASCENT("Ascent", TextColor.color(0xCFE6F5),
            "You step up full blocks",
            Material.FEATHER, Material.RABBIT_HIDE, Fits.BOOTS),
    GREENWOOD("Greenwood", TextColor.color(0x6FA84F),
            "You climb walls as ladders; sneak to hold fast",
            Material.VINE, Material.STICK, Fits.BOOTS);

    private final String displayName;
    private final TextColor color;
    private final String effect;
    private final Material ingredientA;
    private final Material ingredientB;
    private final List<Tag<Material>> fits;

    Rune(String displayName, TextColor color, String effect, Material ingredientA, Material ingredientB,
         List<Tag<Material>> fits) {
        this.displayName = displayName;
        this.color = color;
        this.effect = effect;
        this.ingredientA = ingredientA;
        this.ingredientB = ingredientB;
        this.fits = fits;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String displayName() {
        return displayName;
    }

    public TextColor color() {
        return color;
    }

    /** One line saying what the rune does, for lore. */
    public String effect() {
        return effect;
    }

    /** Placed at the corners of the rune-stone recipe. */
    public Material ingredientA() {
        return ingredientA;
    }

    /** Placed at the edges of the rune-stone recipe. */
    public Material ingredientB() {
        return ingredientB;
    }

    public boolean fits(Material material) {
        for (Tag<Material> tag : fits) {
            if (tag.isTagged(material)) return true;
        }
        return false;
    }

    public static @Nullable Rune byId(@Nullable String id) {
        if (id == null) return null;
        for (Rune rune : values()) {
            if (rune.id().equals(id)) return rune;
        }
        return null;
    }

    /** Which items each rune can go on. */
    private static final class Fits {
        static final List<Tag<Material>> MELEE = List.of(Tag.ITEMS_SWORDS, Tag.ITEMS_AXES, Tag.ITEMS_SPEARS,
                Tag.ITEMS_ENCHANTABLE_MACE, Tag.ITEMS_ENCHANTABLE_TRIDENT);
        static final List<Tag<Material>> FROST = List.of(Tag.ITEMS_SWORDS, Tag.ITEMS_AXES, Tag.ITEMS_SPEARS,
                Tag.ITEMS_ENCHANTABLE_MACE, Tag.ITEMS_ENCHANTABLE_TRIDENT, Tag.ITEMS_ENCHANTABLE_BOW,
                Tag.ITEMS_ENCHANTABLE_CROSSBOW);
        static final List<Tag<Material>> PICKAXE = List.of(Tag.ITEMS_PICKAXES);
        static final List<Tag<Material>> HOE = List.of(Tag.ITEMS_HOES);
        static final List<Tag<Material>> AXE = List.of(Tag.ITEMS_AXES);
        static final List<Tag<Material>> SHOVEL = List.of(Tag.ITEMS_SHOVELS);
        static final List<Tag<Material>> FISHING = List.of(Tag.ITEMS_ENCHANTABLE_FISHING);
        static final List<Tag<Material>> BOW = List.of(Tag.ITEMS_ENCHANTABLE_BOW, Tag.ITEMS_ENCHANTABLE_CROSSBOW);
        static final List<Tag<Material>> BOOTS = List.of(Tag.ITEMS_FOOT_ARMOR);
        static final List<Tag<Material>> ALL = List.of(Tag.ITEMS_SWORDS, Tag.ITEMS_AXES, Tag.ITEMS_SPEARS,
                Tag.ITEMS_ENCHANTABLE_MACE, Tag.ITEMS_ENCHANTABLE_TRIDENT, Tag.ITEMS_ENCHANTABLE_BOW,
                Tag.ITEMS_ENCHANTABLE_CROSSBOW, Tag.ITEMS_PICKAXES, Tag.ITEMS_SHOVELS, Tag.ITEMS_HOES,
                Tag.ITEMS_ENCHANTABLE_FISHING);
    }
}
