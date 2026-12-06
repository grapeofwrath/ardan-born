# Every smithing upgrade, at a real table with the client, and rune inscription.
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
            ("mathom", "diamond_sword", "sting"), ("mathom", "stick", "longbottom_pipe"),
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
r(f"clear {P}")
summary()
