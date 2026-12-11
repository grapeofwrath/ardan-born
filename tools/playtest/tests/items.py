# Every item by command, every recipe, and the guards that keep our items out of vanilla recipes.
from playtest import *

setup()
r("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "time set noon",
  "weather clear", "difficulty normal", "gamerule natural_health_regeneration false", f"gamemode survival {P}",
  "gamerule send_command_feedback true")

sect("give")
ids = []
for s in "arkenstone alqualonde thorondor lorien mithril gondolin citadel imladris isengard carrock edoras".split():
    for t in ("diamond", "netherite"):
        ids += [f"{s}_{t}_{p}" for p in ("helmet", "chestplate", "leggings", "boots")]
ids += """arkenstone pearl_of_osse feather_of_thorondor honey_of_beorn light_of_the_trees mallorn_leaf star_of_elendil
 evenstar mathom white_hand banner_of_the_mark spear_of_the_havens aeglos_diamond aeglos_netherite
 arkenstone_pickaxe_diamond hunting_bow phial_of_galadriel horn_of_gondor miruvor bridle_of_asfaloth map_of_moon_letters scimitar_of_isengard_diamond
 axe_of_azaghal_diamond net_of_the_havens breath_of_manwe bow_of_the_galadhrim hithlain sting_diamond longbottom_pipe
 orcrist_diamond anduril_diamond hadhafang_diamond orc_draught skin_changers_claw spear_of_the_mark_diamond
 barding_of_the_mark_diamond athelas ring_seven ring_nine""".split()
for i in ids:
    r(f"clear {P}")
    o = r(f"ardanborn give {P} {i}")
    ok(o.startswith("Gave 1"), f"give {i}", o)
ok("Unknown" in r(f"ardanborn give {P} nonsense"), "give unknown rejected")
ok("Not a unique" in r("ardanborn ring release seven"), "release non-unique rejected")

sect("craft")


def craft(shape, key):
    """Crafts in a crafter from rows of three keys (' ' for empty). Returns the item id and custom data made."""
    items = [f'{{Slot:{i}b,id:"{key[c]}",count:1}}' for i, c in enumerate("".join(shape)) if c != " "]
    r("kill @e[type=item]", "setblock 10 -60 10 air", "setblock 10 -59 10 air",
      f"setblock 10 -60 10 crafter[orientation=up_north]{{Items:[{','.join(items)}]}}", "setblock 11 -60 10 redstone_block")
    nap(0.7)
    o = r("data get entity @e[type=item,limit=1] Item.id")
    # The item's id alone: the whole custom data is cut short, and with custom models on the id comes late in it.
    c = r('data get entity @e[type=item,limit=1] Item.components."minecraft:custom_data".PublicBukkitValues."ardanborn:item"')
    r("setblock 11 -60 10 air", "kill @e[type=item]")
    return f"{o} {c}"


d = {"G": "gold_ingot", "D": "diamond"}
templates = [("arkenstone", "amethyst_shard", "emerald"), ("pearl_of_osse", "prismarine_crystals", "nautilus_shell"),
             ("feather_of_thorondor", "feather", "spyglass"), ("honey_of_beorn", "honeycomb", "honey_block"),
             ("light_of_the_trees", "glowstone_dust", "glow_berries"), ("mallorn_leaf", "oak_leaves", "string"),
             ("star_of_elendil", "quartz", "iron_ingot"), ("evenstar", "ender_pearl", "glow_ink_sac"),
             ("mathom", "pumpkin_pie", "iron_ingot"), ("white_hand", "coal_block", "white_dye"),
             ("banner_of_the_mark", "hay_block", "leather")]
for tid, u, v in templates:
    o = craft(["UVU", "GDG", "UVU"], {**d, "U": u, "V": v})
    ok(f'"{tid}"' in o, f"craft {tid}", "" if re.search("custom|ardan", o) else o)

sect("guards")
o = craft(["PP ", "PP ", "   "], {"P": "prismarine_shard"})
ok('prismarine"' in o, "control: vanilla prismarine crafts", o)
runes = {"westernesse": ("bone", "gold_nugget"), "warning": ("glow_ink_sac", "lapis_lazuli"),
         "frost": ("blue_ice", "snowball"), "delving": ("coal", "raw_iron"), "harvest": ("wheat", "bone_meal"),
         "vein": ("redstone", "iron_ingot")}
for name in sorted(runes):
    a, b = runes[name]
    o = craft(["ABA", "BXB", "ABA"], {"A": a, "B": b, "X": "amethyst_shard"})
    ok("rune_stone" in o, f"craft rune {name}", o)


# guarded: custom prismarine crystals in sea lantern; custom stick in torch
def gcraft(items, name, want):
    r("kill @e[type=item]", "setblock 10 -60 10 air", f"setblock 10 -60 10 crafter[orientation=up_north]{{Items:[{items}]}}",
      "setblock 11 -60 10 redstone_block")
    nap(0.7)
    o = r("data get entity @e[type=item,limit=1] Item.id")
    r("setblock 11 -60 10 air")
    ok((1 if "entity data" in o else 0) == want, name, o)


def c(item_id):
    return f'components:{{"minecraft:custom_data":{{PublicBukkitValues:{{"ardanborn:item":"{item_id}"}}}}}}'


sh = ",".join(f'{{Slot:{i}b,id:"prismarine_shard",count:1}}' for i in (0, 2, 6, 8))
pc = ",".join(f'{{Slot:{i}b,id:"prismarine_crystals",count:1}}' for i in (1, 3, 4, 5, 7))
pg = ",".join(f'{{Slot:{i}b,id:"prismarine_crystals",count:1,{c("mathom")}}}' for i in (1, 3, 4, 5, 7))
gcraft(f"{sh},{pc}", "vanilla sea lantern crafts", 1)
gcraft(f"{sh},{pg}", "templates refused in sea lantern", 0)
gcraft('{Slot:0b,id:"coal",count:1},{Slot:3b,id:"stick",count:1}', "vanilla torch crafts", 1)
gcraft(f'{{Slot:0b,id:"coal",count:1}},{{Slot:3b,id:"stick",count:1,{c("longbottom_pipe")}}}', "pipe refused in torch", 0)
gcraft('{Slot:0b,id:"lead",count:1}', "noop", 0)
gcraft(f'{{Slot:0b,id:"flint",count:1,{c("skin_changers_claw")}}},{{Slot:1b,id:"iron_ingot",count:1}}',
       "claw refused in flint&steel", 0)
gcraft(f'{{Slot:0b,id:"breeze_rod",count:1,{c("breath_of_manwe")}}}', "Manwe refused in wind charge", 0)
r(f'setblock 12 -60 12 furnace{{Items:[{{Slot:0b,id:"raw_iron",count:1}},{{Slot:1b,id:"stick",count:1,{c("longbottom_pipe")}}}]}}')
nap(1.5)
ok("stick" in r("data get block 12 -60 12 Items[{Slot:1b}].id"), "pipe not burned as fuel")
r("setblock 12 -60 12 air")
r("kill @e[type=item]")
summary()
