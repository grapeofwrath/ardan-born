package dev.grapeofwrath.ardanborn.weapons;

import org.jetbrains.annotations.Nullable;

import java.util.Map;

/// One-line summaries of every race item's powers, for the tooltips of the race items menu ([RaceItemsMenu]).
/// The item lore and the wiki keep the full wording; these only need to be short and complete.
final class Briefs {
    private Briefs() {}

    /// What an item does for anyone, and what more for its own people (null if nothing more).
    record Item(String anyone, @Nullable String own) {}

    /// Armor effects by effect id: what the effect does, with what more its people get.
    private static final Map<String, String> ARMOR = Map.ofEntries(
            // Citadel (Dúnedain)
            Map.entry("steadfast", "Weakness cannot touch you. The Dúnedain shake off other ills sooner."),
            Map.entry("white_tree", "Unharmed a while, you slowly heal; the Dúnedain heal faster."),
            Map.entry("striders_gait", "Sprint a while and you gain Speed; the Dúnedain sooner."),
            Map.entry("numenorean", "Your boats take no harm, and fish bite sooner; sooner still for the Dúnedain."),
            Map.entry("last_alliance", "Brought low, you and those near gain Strength and Speed; it returns sooner for the Dúnedain."),
            // Edoras (Rohirrim)
            Map.entry("horsetail_crest", "Riding, projectiles hurt you less. The Rohirrim's mounts are spared too."),
            Map.entry("wind_in_the_grass", "Foes slain while riding yield more experience; more for the Rohirrim."),
            Map.entry("firm_in_the_saddle", "Riding, your attacks recover faster; faster for the Rohirrim."),
            Map.entry("trampling", "Your galloping mount tramples monsters; harder for the Rohirrim."),
            Map.entry("death", "Each foe slain while riding adds melee damage for a while; more for the Rohirrim."),
            // Gondolin (Noldor)
            Map.entry("unclouded", "Blindness and Darkness cannot touch you. Foes the Noldor strike glow."),
            Map.entry("spell_ward", "Magic, Wither and dragon's breath hurt you less; less for the Noldor."),
            Map.entry("lore_wise", "Race item and armor cooldowns are shorter; shorter for the Noldor."),
            Map.entry("helcaraxe", "You do not freeze, and go faster on snow and ice; faster for the Noldor."),
            Map.entry("wrath_of_fingolfin", "Slay undead or creatures of the Nether, and your next hit bursts upon monsters near. The Noldor need slay fewer."),
            // Lórien (Silvan Elves)
            Map.entry("far_sighted", "Arrows from afar deal more damage; more for the Silvan Elves."),
            Map.entry("elusive", "Mobs at times miss you, more often in woodland. The Silvan Elves tangle the attacker."),
            Map.entry("leaf_light", "An arrow hit gives you Speed; the Silvan Elves are swifter in woodland."),
            Map.entry("bough_runner", "Falls hurt you half, and sprinting in woodland costs no hunger. The Silvan Elves may drift down."),
            Map.entry("galadhrim_volley", "Arrow hits may strike a second monster; more often for the Silvan Elves."),
            // Alqualondë (Teleri)
            Map.entry("friend_of_osse", "Drowned, guardians and pufferfish leave you be. The Teleri have Dolphin's Grace."),
            Map.entry("swan_mail", "In water or rain you take less damage, and there the Teleri heal."),
            Map.entry("undertow", "A mob that strikes you may be swept back; more often for the Teleri."),
            Map.entry("wave_walker", "You may sprint across water a while; longer for the Teleri."),
            Map.entry("song_of_the_sea", "In water or rain your hits may heal you and those near; more often for the Teleri."),
            // Arkenstone (Dwarves)
            Map.entry("ore_sense", "Sneak and right-click with a pickaxe, and ores near glow through the stone. The Dwarves sense further."),
            Map.entry("unmoved", "Knockback and blasts move you less. The Dwarves take less damage deep below."),
            Map.entry("dwarf_march", "Sprinting deep below costs no hunger. The Dwarves gain Haste after mining ore."),
            Map.entry("snowtread", "You walk on powder snow and do not freeze. The Dwarves fall softer deep below, and in netherite go faster on stone."),
            Map.entry("durins_wealth", "Mined ore may drop double; more often for the Dwarves."),
            // Mithril (Hobbits)
            Map.entry("merry_heart", "Eating gives you Regeneration. For Hobbits it lasts longer, and is shared with those near."),
            Map.entry("mithril", "Heavy blows are lessened. Hobbits are spared more, and are not thrown back."),
            Map.entry("stones_throw", "Snowballs and eggs hurt monsters and draw their wrath; harder from Hobbits."),
            Map.entry("there_and_back", "Sprinting costs less hunger; less for Hobbits."),
            Map.entry("fellowship", "You and those near take less damage; less if a Hobbit wears it."),
            // Thorondor (Great Eagles)
            Map.entry("hawk_sight", "Hostile mobs you look upon glow; further and longer for the Eagles. Hold it to zoom."),
            Map.entry("storm_feathers", "A mob that strikes you may be pushed back; more often for the Eagles."),
            Map.entry("talon_grip", "Your hits may lift the foe; more often for the Eagles."),
            Map.entry("updraft", "Sneak in mid-air to leap again. When the Eagles land hard, a gust drives back mobs."),
            Map.entry("windlord", "After a glide or a fall your hits deal more damage; longer for the Eagles."),
            // Carrock (Beornings)
            Map.entry("honey_fed", "Honey bottles heal you; more for the Beornings."),
            Map.entry("beeswax", "A mob that strikes you may be poisoned; more often for the Beornings."),
            Map.entry("great_bounds", "You jump higher; the Beornings higher still at night."),
            Map.entry("wild_ways", "Berry bushes do you no harm, and you go faster on grass; faster for the Beornings at night."),
            Map.entry("maul", "Every few hits strike also the monsters near; more often for the Beornings at night."));

    /// Weapons and tools by item id.
    private static final Map<String, Item> ITEMS = Map.ofEntries(
            Map.entry("anduril", new Item("Sets the undead alight, and strikes harder with allies near.", "it counts you as one more ally")),
            Map.entry("horn_of_gondor", new Item("Blow it: you and those near gain Strength and Resistance, and iron golems rally to you.",
                    "Hope Unquenched is renewed")),
            Map.entry("spear_of_the_mark", new Item("Deals more damage while you ride.", "more still")),
            Map.entry("barding_of_the_mark", new Item("The horse that wears it takes less damage.", "it heals while you ride")),
            Map.entry("orcrist", new Item("Deals more damage to illagers, piglins and the zombified.", "it weakens those it strikes")),
            Map.entry("phial_of_galadriel", new Item("Raise it: monsters glow, spiders are burned back, and darkness lifts. In the off-hand it gives light.",
                    "it reaches further, cures those near, and is ready sooner")),
            Map.entry("bow_of_the_galadhrim", new Item("Full-drawn arrows deal more damage to unhurt foes.", "and slow them")),
            Map.entry("hithlain", new Item("Right-click a block to be drawn to it, at a cost of hunger.", "it reaches further and costs less")),
            Map.entry("spear_of_the_havens", new Item("Thrown, it returns; with Channeling it calls lightning in water or rain.", "it deals more damage")),
            Map.entry("net_of_the_havens", new Item("Cast it: the monsters where you look are slowed.", "the netted are hurt as well")),
            Map.entry("axe_of_azaghal", new Item("Deals more damage to great foes.", "more still")),
            Map.entry("arkenstone_pickaxe", new Item("Mines 3×3, or one block while you sneak.", "the extra blocks cost no durability")),
            Map.entry("sting", new Item("Deals more damage to spiders.", "and to any mob not hunting them")),
            Map.entry("longbottom_pipe", new Item("You and those near gain Regeneration, and Shadow is lifted.",
                    "the smoke lingers, feeding and healing all who come near")),
            Map.entry("aeglos", new Item("Deals more damage to foes that glow.", "foes struck while gliding are made to glow")),
            Map.entry("breath_of_manwe", new Item("Throws back monsters near, and gives Slow Falling to you and those near.", "it reaches further")),
            Map.entry("hunting_bow", new Item("Its arrows fly a while without falling.", "they deal more damage at night")),
            Map.entry("skin_changers_claw", new Item("Use it: more melee damage and speed for a while.", "it lasts longer at night")));

    static @Nullable String armor(String effectId) {
        return ARMOR.get(effectId);
    }

    static @Nullable Item item(String itemId) {
        return ITEMS.get(itemId);
    }
}
