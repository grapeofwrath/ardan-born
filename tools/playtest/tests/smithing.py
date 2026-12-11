# Every smithing upgrade, at a real table with the client, rune inscription, and the grindstone.
from playtest import *

setup()
sect("weapons and artifacts")


def made(want, name):
    ok(holds(f"*[minecraft:custom_data~{{PublicBukkitValues:{{{want}}}}}]"), f"smith {name}")


upgrades = [("pearl_of_osse", "trident", "spear_of_the_havens"), ("feather_of_thorondor", "diamond_spear", "aeglos"),
            ("feather_of_thorondor", "breeze_rod", "breath_of_manwe"), ("arkenstone", "diamond_pickaxe", "arkenstone_pickaxe"),
            ("arkenstone", "netherite_axe", "axe_of_azaghal"), ("honey_of_beorn", "bow", "hunting_bow"),
            ("honey_of_beorn", "flint", "skin_changers_claw"), ("light_of_the_trees", "glass_bottle", "phial_of_galadriel"),
            ("light_of_the_trees", "netherite_sword", "orcrist"), ("star_of_elendil", "goat_horn", "horn_of_gondor"),
            ("star_of_elendil", "diamond_sword", "anduril"), ("evenstar", "saddle", "bridle_of_asfaloth"),
            ("evenstar", "diamond_sword", "hadhafang"), ("white_hand", "diamond_sword", "scimitar_of_isengard"),
            ("white_hand", "glass_bottle", "orc_draught"), ("pearl_of_osse", "lead", "net_of_the_havens"),
            ("mallorn_leaf", "bow", "bow_of_the_galadhrim"), ("mallorn_leaf", "lead", "hithlain"),
            ("mathom", "diamond_sword", "sting"), ("mathom", "brush", "longbottom_pipe"),
            ("banner_of_the_mark", "netherite_spear", "spear_of_the_mark"),
            ("banner_of_the_mark", "diamond_horse_armor", "barding_of_the_mark")]
for template, base, result in upgrades:
    smith(template, f"minecraft:{base}")
    made(f'"ardanborn:item":"{result}"', f"{template}+{base}")

sect("armor")
sets = {"arkenstone": "arkenstone", "pearl_of_osse": "alqualonde", "feather_of_thorondor": "thorondor",
        "mallorn_leaf": "lorien", "mathom": "mithril", "light_of_the_trees": "gondolin", "star_of_elendil": "citadel",
        "evenstar": "imladris", "white_hand": "isengard", "honey_of_beorn": "carrock", "banner_of_the_mark": "edoras"}
for template in sorted(sets):
    for piece in ("helmet", "chestplate", "leggings", "boots"):
        smith(template, f"minecraft:diamond_{piece}")
        made(f'"ardanborn:armor_set":"{sets[template]}"', f"{template}+diamond_{piece}")

sect("netherite upgrades")
for gear, made_as, armor_set in [("citadel_diamond_chestplate", "netherite_chestplate", "citadel"),
                                 ("arkenstone_diamond_boots", "leather_boots", "arkenstone"),
                                 ("lorien_diamond_chestplate", "leather_chestplate", "lorien"),
                                 ("mithril_diamond_chestplate", "chainmail_chestplate", "mithril"),
                                 ("alqualonde_diamond_helmet", "turtle_helmet", "alqualonde")]:
    smith("minecraft:netherite_upgrade_smithing_template", gear, "minecraft:netherite_ingot")
    ok(holds(f'minecraft:{made_as}[minecraft:custom_data~{{PublicBukkitValues:{{"ardanborn:armor_set":"{armor_set}"}}}}]')
       and not holds("minecraft:netherite_ingot"), f"netherite {gear}")

sect("runes")
smith("rune_stone_westernesse", "minecraft:diamond_sword", "minecraft:lapis_lazuli")
ok(not holds("minecraft:diamond_sword[minecraft:custom_data]"), "non-Smith cannot inscribe")
set_class("smith")
smith("rune_stone_westernesse", "minecraft:diamond_sword", "minecraft:lapis_lazuli")
ok(holds("minecraft:diamond_sword[minecraft:custom_data]"), "Smith inscribes")
for i in range(9):
    if re.search(r"(?i)passed", r(f"execute if items entity {P} hotbar.{i} minecraft:diamond_sword[minecraft:custom_data]")):
        r(f"item replace entity {P} hotbar.0 from entity {P} hotbar.{i}")
xdo("key 1")
r("setblock 0 -60 2 air")
here()
v1("husk")
nap(0.4)
near(hit(10), 13, "Westernesse +30% undead")
v1("pillager")
near(hit(10), 10, "Westernesse not illager")
smith("rune_stone_ascent", "arkenstone_diamond_boots", "minecraft:lapis_lazuli")
ok(holds('minecraft:leather_boots[minecraft:custom_data~{PublicBukkitValues:{"ardanborn:armor_set":"arkenstone",'
         '"ardanborn:runes":["ascent"]}}]'), "Smith inscribes Ascent on Arkenstone boots")
set_class("herbalist")

sect("grindstone")
# Purpur's grindstone.remove-attributes strips custom data, attributes, model data and dye from the result. Our
# items get theirs back; a vanilla item shows the setting is on.
PURPUR = ROOT / "run-test/purpur.yml"
purpur_was = PURPUR.read_text()
PURPUR.write_text(re.sub(r"(\n    grindstone:\n(?:      .*\n)*?      remove-attributes: )false", r"\1true", purpur_was))
r("purpur reload")


def to_first(predicate):
    """Moves the first item matching `predicate` to hotbar.0 and empties every other slot."""
    found = next(i for i in range(36)
                 if re.search(r"(?i)passed", r(f"execute if items entity {P} container.{i} {predicate}")))
    if found:
        r(f"item replace entity {P} hotbar.0 from entity {P} container.{found}")
    r(*(f"item replace entity {P} container.{i} with air" for i in range(1, 36)))


to_first("minecraft:leather_boots[minecraft:custom_data]")


def comp(slot, component):
    """A component of the item in a hotbar slot (from 0), or None when it has none."""
    out = r(f'data get entity {P} Inventory[{{Slot:{slot}b}}].components."{component}"')
    return None if re.search(r"(?i)found no elements", out) else out


def grind(slots=1):
    """Grinds the first one or two hotbar items at a real grindstone; the result lands in the inventory."""
    r("setblock 0 -60 2 grindstone[face=floor]", f"tp {P} 0.5 -60 0.5 0 35")
    nap(0.4)
    xdo("key 9")
    nap(0.2)
    xdo("click 3")
    nap(0.7)
    for i in range(1, slots + 1):
        slot(i)
        nap(0.3)
    xdo("keydown shift mousemove 525 158 sleep 0.3 click 1 sleep 0.3 keyup shift")
    nap(0.3)
    xdo("key Escape")
    nap(0.4)
    r("setblock 0 -60 2 air")
    to_first("*")  # the result, the only item left


def enchant(enchantment, name):
    """Enchants the item in hotbar.0, holding it first."""
    xdo("key 1")
    nap(0.4)
    ok("Applied" in r(f"enchant {P} minecraft:{enchantment} 2"), f"{name} enchanted")


enchant("unbreaking", "runed boots")
dye, mods = comp(0, "minecraft:dyed_color"), comp(0, "minecraft:attribute_modifiers")
grind()
ok(comp(0, "minecraft:enchantments") is None, "the grindstone takes the enchantment")
ok(holds('minecraft:leather_boots[minecraft:custom_data~{PublicBukkitValues:{"ardanborn:armor_set":"arkenstone",'
         '"ardanborn:runes":["ascent"]}}]'), "boots keep their set and rune")
ok(comp(0, "minecraft:dyed_color") == dye and dye is not None, "boots keep their dye")
ok(comp(0, "minecraft:attribute_modifiers") == mods and mods is not None, "boots keep their tier's armor")

r(f"clear {P}", f"ardanborn give {P} arkenstone_diamond_helmet", f"ardanborn give {P} arkenstone_diamond_helmet")
enchant("protection", "Arkenstone helmet")
r(f"item modify entity {P} hotbar.0 {{function:\"minecraft:set_damage\",damage:0.5}}",
  f"item modify entity {P} hotbar.1 {{function:\"minecraft:set_damage\",damage:0.5}}")
grind(2)
ok(holds('minecraft:diamond_helmet[minecraft:custom_data~{PublicBukkitValues:{"ardanborn:armor_set":"arkenstone"}}]'),
   "two helmets ground together keep the set")
ok(comp(0, "minecraft:custom_model_data") is not None, "and their model data")
ok(comp(0, "!minecraft:attribute_modifiers") is None, "and their armor")
ok(comp(0, "minecraft:enchantments") is None, "but not the enchantment")

r(f"clear {P}", f"give {P} minecraft:diamond_helmet")
enchant("protection", "vanilla helmet")
grind()
ok(comp(0, "!minecraft:attribute_modifiers") is not None, "a vanilla helmet loses its armor (the setting is on)")
PURPUR.write_text(purpur_was)
r("purpur reload", f"clear {P}")
summary()
