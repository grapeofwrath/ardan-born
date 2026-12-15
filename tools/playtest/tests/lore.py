# The 1.1 additions: new adornments, runes, lore items, and the new places rings, adornments and lore
# items are found. About 20 minutes.
from collections import Counter

from playtest import *

setup()
heritage("human")
r("gamerule keep_inventory true", "gamerule max_block_modifications 100000", f"effect clear {P}")


# ------------------------------------------------------------------ helpers
def worn(slot_name):
    return bool(re.search(r"(?i)passed", r(f'execute if data entity {P} BukkitValues."ardanborn:adornment_{slot_name}"')))


def inv():
    """Adornments (built on nautilus shells) in the tester's inventory."""
    return num(r(f"clear {P} minecraft:nautilus_shell 0"), r"Found (\d+)", int) or 0


def opens():
    r(f"execute as {P} run adornments")
    nap(1.2)


def shut():
    xdo("key Escape")
    nap(.8)


def shift_cl(column, y):
    xdo(f"mousemove {281 + 36 * column} {y}")
    nap(.35)
    xdo("keydown shift")
    nap(.2)
    xdo("click 1")
    nap(.2)
    xdo("keyup shift")
    nap(.5)


def bare():
    opens()
    for column in (2, 4, 6):
        shift_cl(column, 159)
    shut()
    r(f"clear {P}")


def wearit(item):
    bare()
    r(f"ardanborn give {P} {item}")
    nap(.3)
    xdo("key 1")
    face(0, -40)
    rc()
    nap(.5)
    ok(inv() == 0, f"wears {item}")


def drops(item):
    """How many dropped items carry this ardanborn item id."""
    return cnt(f'@e[type=item,nbt={{Item:{{components:{{"minecraft:custom_data":{{PublicBukkitValues:{{"ardanborn:item":"{item}"}}}}}}}}}}]')


def held(item):
    return num(r(f'clear {P} *[custom_data~{{PublicBukkitValues:{{"ardanborn:item":"{item}"}}}}] 0'), r"Found (\d+)", int) or 0


def craft(*slots):
    """Crafts in a crafter: rows of three, each slot an item SNBT body or ' '. Returns '<ardanborn id> count: <n>'."""
    items = [f"{{Slot:{i}b,{s},count:1}}" for i, s in enumerate(slots) if s != " "]
    r("kill @e[type=item]", "setblock 10 -60 10 air",
      f"setblock 10 -60 10 crafter[orientation=up_north]{{Items:[{','.join(items)}]}}", "setblock 11 -60 10 redstone_block")
    nap(.7)
    # The one made of our items (a crafted honey bottle also leaves a glass bottle behind).
    q = '@e[type=item,limit=1,nbt={Item:{components:{"minecraft:custom_data":{}}}}]'
    made = r(f'data get entity {q} Item.components."minecraft:custom_data".PublicBukkitValues."ardanborn:item"')
    n = num(r(f"data get entity {q} Item.count"), r": (\d+)", int)
    r("setblock 11 -60 10 air", "setblock 10 -60 10 air", "kill @e[type=item]")
    return f"{made} count: {n or 0}"


def item_id(name):
    return f'id:"minecraft:{name}"'


def grid(shape, key):
    return craft(*(" " if c == " " else item_id(key[c]) for c in "".join(shape)))


def fillchests(table, rounds, *items):
    """Fills and breaks 500 chests of a loot table, rounds times; counts adornments and the given ardanborn items."""
    n = Counter()
    for _ in range(rounds):
        r(f'fill 8 -60 8 17 -51 12 chest{{LootTable:"minecraft:{table}"}}', "fill 8 -60 8 17 -51 12 air destroy")
        nap(1)
        for item in items:
            n[item] += drops(item)
        n["adornment"] += cnt('@e[type=item,nbt={Item:{id:"minecraft:nautilus_shell",components:{"minecraft:custom_data":{}}}}]')
        r("kill @e[type=item]")
    return n


def rings(table, rounds):
    """Fills and breaks 500 chests of a loot table, rounds times; counts each ring."""
    n = Counter()
    for _ in range(rounds):
        r(f'fill 8 -60 8 17 -51 12 chest{{LootTable:"minecraft:{table}"}}', "fill 8 -60 8 17 -51 12 air destroy")
        nap(1)
        for t in ("seven", "nine", "narya", "nenya", "vilya", "one"):
            n[t] += cnt(f'@e[type=item,nbt={{Item:{{components:{{"minecraft:custom_data":{{PublicBukkitValues:{{"ardanborn:ring":"{t}"}}}}}}}}}}]')
        r("kill @e[type=item]")
    return n


# ------------------------------------------------------------------ give
if section("give"):
    for item in """nauglamir elessar leaf_brooch_of_lorien black_arrow_of_bard cloak_of_tuor grey_cloak_of_mithrandir
     girdle_of_melian barrow_blade_sheath burglars_pouch rune_stone_cleaving rune_stone_breadth rune_stone_ulmo
     rune_stone_seeking rune_stone_aule rune_stone_ascent rune_stone_greenwood lembas ale_of_the_prancing_pony rangers_salve arrows_of_the_galadhrim
     staff_of_radagast staff_of_gandalf bridle_of_asfaloth pukel_man palantir red_arrow horn_of_ulumuri stone_of_erech dragon_helm_of_dor_lomin boots_of_beren
     dragon_scale_shield""".split():
        r(f"clear {P}")
        o = r(f"ardanborn give {P} {item}")
        ok(o.startswith("Gave 1"), f"give {item}", o)
    ok("Unknown" in r(f"ardanborn give {P} thrors_map"), "no Thror's Map")
    r(f"clear {P}")

# ------------------------------------------------------------------ craft
if section("craft"):
    runes = {"cleaving": ("flint", "iron_nugget"), "breadth": ("clay_ball", "gravel"), "ulmo": ("prismarine_shard", "kelp"),
             "seeking": ("feather", "spider_eye"), "aule": ("gold_ingot", "iron_ingot"),
             "ascent": ("feather", "rabbit_hide"), "greenwood": ("vine", "stick")}
    for name in sorted(runes):
        a, b = runes[name]
        o = grid(["ABA", "BXB", "ABA"], {"A": a, "B": b, "X": "amethyst_shard"})
        ok(f'rune_stone_{name}"' in o, f"craft rune {name}", "" if "rune" in o else o)
    o = grid(["LWL", "WGW", "LHL"], {"L": "birch_leaves", "W": "wheat", "G": "golden_apple", "H": "honey_bottle"})
    ok('"lembas"' in o and "count: 4" in o, "craft lembas x4 (any leaves)", "" if "lembas" in o else o)
    o = craft('id:"minecraft:potion",components:{"minecraft:potion_contents":{potion:"minecraft:water"}}', item_id("wheat"),
              item_id("sugar"))
    ok('"ale_of_the_prancing_pony"' in o, "craft ale", "" if "ale" in o else o)
    o = craft('id:"minecraft:potion",components:{"minecraft:potion_contents":{potion:"minecraft:swiftness"}}', item_id("wheat"),
              item_id("sugar"))
    ok("ale_of" not in o, "no ale from another potion")
    o = craft(item_id("kelp"), item_id("honey_bottle"), item_id("glow_berries"))
    ok('"rangers_salve"' in o and "count: 2" in o, "craft salve x2", "" if "salve" in o else o)
    o = grid([" A ", "SSS", "FFF"], {"A": "amethyst_shard", "S": "stick", "F": "feather"})
    ok('"arrows_of_the_galadhrim"' in o and "count: 8" in o, "craft arrows x8", "" if "galadhrim" in o else o)
    o = grid(["LFL", "MEM", "LSL"], {"L": "oak_leaves", "F": "feather", "M": "moss_block", "E": "emerald", "S": "stick"})
    ok('"staff_of_radagast"' in o, "craft staff", "" if "radagast" in o else o)
    o = grid(["BGB", "DID", "BRB"], {"B": "glowstone", "G": "gold_block", "D": "diamond", "I": "glow_ink_sac", "R": "blaze_rod"})
    ok('"staff_of_gandalf"' in o, "craft Staff of Gandalf", "" if "gandalf" in o else o)
    o = grid(["WLW", "PSP", "WNW"], {"W": "white_wool", "L": "lead", "P": "prismarine_shard", "S": "saddle",
                                     "N": "nautilus_shell"})
    ok('"bridle_of_asfaloth"' in o, "craft Bridle of Asfaloth", "" if "asfaloth" in o else o)
    o = grid(["PNP", "PGP", "PHP"], {"P": "prismarine_shard", "N": "nautilus_shell", "G": "goat_horn", "H": "heart_of_the_sea"})
    ok('"horn_of_ulumuri"' in o, "craft horn", "" if "ulumuri" in o else o)
    o = grid(["BSB", "SLS", "BEB"], {"B": "polished_blackstone", "S": "soul_sand", "L": "lodestone", "E": "echo_shard"})
    ok('"stone_of_erech"' in o, "craft Stone of Erech", "" if "erech" in o else o)
    o = grid([" P ", "SAS", "SSS"], {"P": "carved_pumpkin", "A": "amethyst_block", "S": "stone"})
    ok('"pukel_man"' in o, "craft Pukel-man", "" if "pukel" in o else o)

# ------------------------------------------------------------------ adornments
if section("adornments"):
    here()
    wearit("nauglamir")
    nap(2.5)
    near(attr("block_break_speed"), 1.15, "Nauglamir below y 0")
    r(f"tp {P} 0.5 10 0.5", f"effect give {P} slow_falling 10")
    nap(1.6)
    near(attr("block_break_speed"), 1, "Nauglamir not above y 0")
    here()
    wearit("cloak_of_tuor")
    nap(1.5)
    near(attr("water_movement_efficiency"), .3, "Tuor swim")
    near(attr("oxygen_bonus"), 1, "Tuor breath")
    wearit("grey_cloak_of_mithrandir")
    nap(1.5)
    near(attr("burning_time"), .5, "Mithrandir burning time")
    heal()
    near(hurt(10, "lava"), 7.5, "Mithrandir lava -25%")
    r(f"effect give {P} fire_resistance 2")
    nap(2.2)
    bare()
    nap(1.5)
    near(attr("block_break_speed"), 1, "attributes gone when bare")
    near(attr("burning_time"), 1, "burning time back")
    wearit("black_arrow_of_bard")
    for m, want in (("ravager", 12.5), ("husk", 10)):
        v1(m, z="2.5")
        near(arrow(10), want, f"Black Arrow vs {m}")
    wearit("barrow_blade_sheath")
    v1("husk", nbt=',BukkitValues:{"ardanborn:ring_servant":1b}')
    near(hit(10), 12, "Barrow-blade vs servant")
    v1("husk")
    near(hit(10), 10, "Barrow-blade vs plain husk")
    bare()
    r("kill @e[type=!player]")

# ------------------------------------------------------------------ runes
if section("runes"):
    here()


    def runed(item, rune):
        return f'minecraft:{item}[custom_data={{PublicBukkitValues:{{"ardanborn:runes":["{rune}"]}}}}]'


    def dug():
        """How many of the 3x3 dirt wall at z 2 are gone."""
        return sum(1 for x in range(-1, 2) for y in range(-60, -57)
                   if re.search(r"(?i)passed", r(f"execute if block {x} {y} 2 air")))


    for item, want in ((runed("diamond_axe", "cleaving"), 12), ("minecraft:diamond_axe", 10)):
        hold(item)
        mob("husk", nbt=',equipment:{head:{id:"minecraft:leather_helmet",count:1,components:{"minecraft:attribute_modifiers":[]}}}')
        near(hit(10), want, f"Cleaving {'on' if 'cleaving' in item else 'off'} vs armored husk")
    hold(runed("diamond_axe", "cleaving"))
    mob("husk")
    near(hit(10), 10, "Cleaving vs unarmored husk")
    r("kill @e[type=!player]")
    r("fill -1 -60 2 1 -58 2 dirt")
    hold(runed("diamond_shovel", "breadth"))
    xdo("key 1")
    r(f"tp {P} 0.5 -60 0.5 0 0")
    nap(.5)
    xdo("mousedown 1")
    nap(.6)
    xdo("mouseup 1")
    nap(.5)
    gone = dug()
    ok(gone == 9, "Breadth digs 3x3", f"{gone} of 9")
    r("kill @e[type=item]", "fill -1 -60 2 1 -58 2 dirt", f"tp {P} 0.5 -60 0.5 0 0")
    nap(.6)
    sneak(1)
    nap(.3)
    xdo("mousedown 1")
    nap(.6)
    xdo("mouseup 1")
    sneak(0)
    nap(.5)
    gone = dug()
    ok(gone == 1, "Breadth sneaking digs one", f"{gone} of 9")
    r("fill -1 -60 2 1 -58 2 air", "kill @e[type=item]")
    r(f"clear {P}",
      f'item replace entity {P} inventory.5 with minecraft:iron_pickaxe[damage=10,custom_data={{PublicBukkitValues:{{"ardanborn:runes":["aule"]}}}}]',
      f'item replace entity {P} inventory.6 with minecraft:iron_pickaxe[damage=10,enchantments={{"minecraft:mending":1}},'
      f'custom_data={{PublicBukkitValues:{{"ardanborn:runes":["aule"]}}}}]')
    nap(31)
    d1 = num(r(f'data get entity {P} Inventory[{{Slot:14b}}].components."minecraft:damage"'), r": (\d+)", int)
    d2 = num(r(f'data get entity {P} Inventory[{{Slot:15b}}].components."minecraft:damage"'), r": (\d+)", int)
    ok(d1 is not None and d1 < 10, "Aule mends in 30 s", f"damage {d1 if d1 is not None else '?'}")
    ok((d2 or 0) == 10, "Aule idle with Mending", f"damage {d2 if d2 is not None else '?'}")
    r(f"clear {P}")
    for boots in (runed("diamond_boots", "ascent"), runed("leather_boots", "ascent")):
        r(f"item replace entity {P} armor.feet with {boots}")
        nap(.7)
        near(attr("step_height"), 1.1, f"Ascent on {boots.split('[')[0]}")
    r(f"ardanborn give {P} arkenstone_netherite_boots", f"item replace entity {P} armor.feet from entity {P} hotbar.0",
      f"item replace entity {P} hotbar.0 with air",
      f'item modify entity {P} armor.feet {{type:"minecraft:set_custom_data",tag:{{PublicBukkitValues:{{"ardanborn:runes":["ascent"]}}}}}}')
    nap(.7)
    near(attr("step_height"), 1.1, "Ascent on Arkenstone netherite boots")
    r(f"clear {P}")
    nap(.7)
    near(attr("step_height"), .6, "Ascent gone with the boots")


    def climbed(block):
        """How far the tester rises in 1.5 s holding forward against a column of block at z 2."""
        r(f"fill 0 -60 2 0 -54 2 {block}")
        here()
        y0 = num(r(f"data get entity {P} Pos[1]"), r"data: (-?[\d.]+)")
        xdo("keydown w")
        nap(1.5)
        y1 = num(r(f"data get entity {P} Pos[1]"), r"data: (-?[\d.]+)")
        xdo("keyup w")
        r("fill 0 -60 2 0 -54 2 air")
        nap(2)
        heal()
        return (y1 or 0) - (y0 or 0)


    r(f"item replace entity {P} armor.feet with {runed('diamond_boots', 'greenwood')}")
    for block in ("oak_log", "stone", "glass"):
        ok(climbed(block) > 1.5, f"Greenwood climbs {block}")
    # A doorway with its door open is walked through, not climbed.
    r(f"item replace entity {P} armor.feet with {runed('diamond_boots', 'greenwood')}",
      "fill -2 -60 2 2 -57 2 stone", "fill 0 -60 2 0 -59 2 air",
      "setblock 0 -60 2 oak_door[half=lower,facing=south,open=true,hinge=left]",
      "setblock 0 -59 2 oak_door[half=upper,facing=south,open=true,hinge=left]")
    here()
    xdo("keydown w")
    nap(1.2)
    xdo("keyup w")
    pos = r(f"data get entity {P} Pos")
    ys = re.findall(r"(-?[\d.]+)d", pos)
    ok(len(ys) == 3 and float(ys[1]) < -59.5 and float(ys[2]) > 3, "Greenwood walks through an open door", pos[-60:])
    r("fill -2 -60 2 2 -57 2 air")
    r(f"item replace entity {P} armor.feet with {runed('diamond_boots', 'ascent')}")
    ok(climbed("stone") < .5, "control: no climbing without Greenwood")
    heritage("silvan")
    r(f"item replace entity {P} armor.feet with air")
    ok(climbed("stone") < .5, "the Silvan no longer climb")
    heritage("human")
    r(f"clear {P}")

# ------------------------------------------------------------------ provisions
if section("provisions"):
    here()
    r(f"effect give {P} hunger 3 200 true")
    nap(3.5)
    r(f"effect clear {P}")
    f0 = food()
    hold("lembas")
    face(0, -30)
    eat()
    ok(food() == 20, "Lembas fills", f"{f0} -> {food()}")
    ok(pdc("lembas_until") is not None, "sustained")
    r(f"effect give {P} hunger 3 200 true")
    nap(3.5)
    ok(food() == 20, "no hunger after Lembas", food())
    r(f"effect clear {P}")
    r(f"clear {P}", f"ardanborn give {P} ale_of_the_prancing_pony 3")
    xdo("key 1")
    face(0, -30)
    eat()
    has(P, "haste", "Ale haste")
    has(P, "regeneration", "Ale regen")
    has(P, "nausea", "one ale, no nausea", 0)
    ok("Found 1" in r(f"clear {P} minecraft:glass_bottle 0"), "ale leaves a bottle")
    eat()
    eat()
    has(P, "nausea", "third ale: nausea")
    r(f"effect clear {P}", f"clear {P}")
    heal()
    r(f"damage {P} 20 minecraft:generic")
    h0 = hp(P)
    hold("rangers_salve")
    face(0, -30)
    rc()
    nap(4.6)
    near(hp(P) - h0, 8, "Salve heals 4 hearts", .15)
    ok(held("rangers_salve") == 0, "salve used up")
    r(f"clear {P}", f"item replace entity {P} hotbar.0 with bow", f"ardanborn give {P} arrows_of_the_galadhrim 8",
      "kill @e[type=arrow]")
    xdo("key 1")
    face(0, -10)
    xdo("mousedown 3")
    nap(1.2)
    xdo("mouseup 3")
    nap(.2)
    near(num(r("data get entity @e[type=arrow,limit=1] damage"), r": ([\d.]+)d"), 3, "Galadhrim arrow damage")
    ok(cnt('@e[type=arrow,nbt={item:{components:{"minecraft:custom_data":{PublicBukkitValues:{"ardanborn:item":'
           '"arrows_of_the_galadhrim"}}}}}]') == 1, "flying arrow remembers itself")
    r("kill @e[type=arrow]", f"clear {P}")
    r("kill @e[type=!player]", 'summon wolf 0.5 -60 2.5 {Tags:["w"],NoAI:1b,Health:4f}')
    hold("staff_of_radagast")
    face(0, 30)
    rc()
    nap(.5)
    ok("[I;" in r("data get entity @e[tag=w,limit=1] Owner"), "Radagast tames a wolf")
    near(num(r("data get entity @e[tag=w,limit=1] Health"), r"([\d.]+)f"), 40, "Radagast heals it to full")
    r("kill @e[tag=w]")
    r(f"clear {P}")
    hold("pukel_man")
    face(0, 60)
    rc()
    nap(.4)
    ok(re.search(r"(?i)passed", r("execute if block 0 -60 1 chiseled_tuff")), "Pukel-man set down")
    r(f"item replace entity {P} hotbar.0 with diamond_pickaxe")
    xdo("key 1")
    face(0, 60)
    xdo("mousedown 1")
    nap(1.5)
    xdo("mouseup 1")
    nap(1)
    r(f"tp @e[type=item] {P}")
    nap(1)
    ok(held("pukel_man") == 1, "broken, it comes back")
    ok(held("chiseled_tuff") == 0 and "Found" not in r(f"clear {P} minecraft:chiseled_tuff 0"), "and not as tuff")
    r(f"clear {P}")
    hold("pukel_man")
    face(0, 60)
    rc()
    nap(.4)
    r(f"tp {P} 0.5 -60 -9.5", "summon tnt 0.5 -60 3.5 {fuse:1}")
    nap(1.5)
    r("fill -5 -63 -3 5 -62 7 dirt", "fill -5 -61 -3 5 -61 7 grass_block", "fill -5 -60 -3 5 -55 7 air")
    here()
    ok(drops("pukel_man") == 1, "blown up, it comes back", drops("pukel_man"))
    r("kill @e[type=item]")
    r("setblock 5 -60 5 chiseled_tuff")
    ok(re.search(r"(?i)passed", r("execute if block 5 -60 5 chiseled_tuff")), "plain tuff is still tuff")
    r("setblock 5 -60 5 air")

# ------------------------------------------------------------------ relics
if section("relics"):
    here()
    r("kill @e[type=!player]", f"clear {P}")
    hold("red_arrow")
    face(0, -30)
    rc()
    nap(.6)
    ok(cnt('@e[type=wolf,nbt={BukkitValues:{"ardanborn:summoned":1b}}]') == 4, "Red Arrow: four wolves")
    ok(cnt(f"@e[type=wolf,nbt={{Owner:[I;{U}]}}]") == 4, "tamed to you")
    ok(held("red_arrow") == 0, "arrow spent")
    r("kill @e[type=wolf]")
    hold("horn_of_ulumuri")
    face(0, -30)
    rc()
    has(P, "conduit_power", "Horn out of water: nothing", 0)
    r("setblock 0 -60 0 water", "setblock 0 -59 0 water")
    nap(.6)
    rc()
    has(P, "conduit_power", "Horn in water: Conduit Power")
    has(P, "dolphins_grace", "and Dolphin's Grace")
    r("setblock 0 -60 0 air", "setblock 0 -59 0 air", f"effect clear {P}")
    r("time set noon", "kill @e[type=vex]")
    hold("stone_of_erech")
    face(0, -30)
    rc()
    ok(cnt("@e[type=vex]") == 0, "Erech: not by day")
    r("time set midnight")
    nap(.3)
    rc()
    nap(.5)
    ok(cnt('@e[type=vex,nbt={BukkitValues:{"ardanborn:summoned":1b}}]') == 3, "Erech at night: three Shades")
    rc()
    nap(.3)
    ok(cnt("@e[type=vex]") == 3, "once a night")
    mob("zombie", z="6.5", hp=40, max=40)
    ph = hp(P)
    nap(6)
    zh = hp()
    ok(zh is not None and zh < 40 or cnt("@e[tag=v]") == 0, "Shades attack monsters", f"zombie {zh if zh is not None else 'dead'}")
    ok(hp(P) >= ph, "and leave you be", f"{hp(P)} from {ph}")
    r("kill @e[type=vex]", "kill @e[tag=v]", "time set noon")
    r(f"clear {P}", f"ardanborn give {P} dragon_helm_of_dor_lomin", f"item replace entity {P} armor.head from entity {P} hotbar.0",
      f"item replace entity {P} hotbar.0 with air")
    heal()
    near(hurt(10, "lava"), 7, "Dragon-helm lava -30%")
    heal()
    near(hurt(10, "generic"), 10, "Dragon-helm other harm unchanged")
    r(f"item replace entity {P} armor.head with air")
    r("ardanborn ring release silmaril", f"clear {P}")
    hold("silmaril")
    nap(1.5)
    has(P, "night_vision", "Silmaril light")
    mob("husk", z="4.5")
    nap(1.5)
    ok(re.search(r"data: [1-9]", r("data get entity @e[tag=v,limit=1] Fire")), "undead near it burn")
    r("kill @e[tag=v]")
    r("ardanborn ring release silmaril")
    nap(61)
    ok(held("silmaril") == 0, "released Silmaril crumbles")
    r(f"clear {P}", f"item replace entity {P} hotbar.0 with air")

# ------------------------------------------------------------------ Boots of Beren
if section("boots of beren"):
    r("kill @e[type=!player]", f"clear {P}")


    def heard(boots):
        """Walks the tester toward a sculk sensor 8 blocks off; True if it stirs."""
        r(f"clear {P}", "setblock 0 -60 6 air")
        if boots:
            r(f"ardanborn give {P} boots_of_beren", f"item replace entity {P} armor.feet from entity {P} hotbar.0",
              f"item replace entity {P} hotbar.0 with air")
        r(f"tp {P} 0.5 -60 -1.5 0 0")
        nap(1)
        r("setblock 0 -60 6 sculk_sensor")
        nap(2.5)  # past anything it heard being set down
        xdo("keydown w")
        stirred = False
        for _ in range(10):
            nap(.1)
            if not re.search(r"(?i)passed", r("execute if block 0 -60 6 sculk_sensor[sculk_sensor_phase=inactive]")):
                stirred = True
        xdo("keyup w")
        nap(.5)
        r("setblock 0 -60 6 air", f"clear {P}")
        return stirred


    heritage("human")
    ok(heard(False), "control: the sculk hears a human walk")
    ok(not heard(True), "Boots of Beren: the sculk does not hear their wearer walk")
    heritage("hobbit")
    ok(not heard(False), "Soft-footed: the sculk does not hear a Hobbit walk")
    heritage("human")
    here()

# ------------------------------------------------------------------ shield
if section("shield"):
    here()
    r("kill @e[type=!player]", f"clear {P}")
    hold("dragon_scale_shield")
    xdo("key 1")
    # An arrow from a still skeleton, sent at the tester while they block: it should come back to the skeleton.
    for sk, (item, want) in enumerate((("dragon_scale_shield", True), ("minecraft:shield", False)), start=1):
        hold(item)
        xdo("key 1")
        r(f'summon skeleton 0.5 -60 14.5 {{Tags:["sk"],NoAI:1b,UUID:[I;7,7,7,{sk}],PersistenceRequired:1b}}')
        face(0, 0)
        xdo("mousedown 3")
        nap(.8)
        b = hp(P)
        r(f"summon arrow 0.5 -58.6 6.5 {{Owner:[I;7,7,7,{sk}],Motion:[0.0d,0.0d,-2.0d],damage:4d}}")
        nap(.25)
        # Sent back: the arrow in flight is the tester's, flying toward the skeleton (+z).
        back = (cnt(f"@e[type=arrow,nbt={{Owner:[I;{U}]}}]") == 1
                and (num(r("data get entity @e[type=arrow,limit=1] Motion[2]"), r": ([\d.]+)d") or 0) > 1)
        nap(1.2)
        xdo("mouseup 3")
        ok(b - hp(P) == 0, f"{item} blocks the arrow")
        ok(back == want, "and sends it back at the shooter" if want else "a plain shield does not")
        r("kill @e[tag=sk]", "kill @e[type=arrow]")
        nap(.5)

# ------------------------------------------------------------------ loot
if section("loot"):
    r("kill @e[type=item]", f"clear {P}", f"tp {P} 0.5 -60 0.5")
    for table, p, k in (("chests/igloo_chest", .20, 2), ("chests/shipwreck_treasure", .20, 2), ("chests/ruined_portal", .10, 3)):
        n = fillchests(table, k)
        prop(n["adornment"] / (500 * k), p, 500 * k, f"adornments in {table} ({n['adornment']})")
    m = rings("chests/abandoned_mineshaft", 3)
    prop(m["seven"] / 1500, .05, 1500, f"Seven in mineshafts ({m['seven']})")
    ok(m["nine"] + m["one"] + m["narya"] == 0, "no other rings in mineshafts")
    nb = rings("chests/nether_bridge", 3)
    prop(nb["nine"] / 1500, .05, 1500, f"Nine in fortresses ({nb['nine']})")
    ok(nb["seven"] + nb["one"] == 0, "no other rings in fortresses")
    mx = fillchests("chests/abandoned_mineshaft", 2)
    prop(mx["adornment"] / 1000, .10, 1000, f"adornments in mineshafts ({mx['adornment']})")
    lb = fillchests("chests/stronghold_corridor", 1, "lembas")
    prop(lb["lembas"] / 500, .1, 500, f"Lembas in strongholds ({lb['lembas']})")
    bb = fillchests("chests/ancient_city", 3, "boots_of_beren")
    prop(bb["boots_of_beren"] / 1500, .10, 1500, f"Boots of Beren in ancient cities ({bb['boots_of_beren']})")
    bb = fillchests("chests/woodland_mansion", 3, "boots_of_beren")
    prop(bb["boots_of_beren"] / 1500, .10, 1500, f"Boots of Beren in woodland mansions ({bb['boots_of_beren']})")
    uniques = ("narya", "nenya", "vilya", "one")
    r(*(f"ardanborn ring release {u}" for u in uniques))
    ec = rings("chests/end_city_treasure", 2)
    prop(ec["seven"] / 1000, .10, 1000, f"Seven in end cities ({ec['seven']})")
    prop(ec["nine"] / 1000, .10, 1000, f"Nine in end cities ({ec['nine']})")
    # Clearing the dropped items between rounds puts the unique rings back, so each is found once a round.
    ok(all(ec[u] == 2 for u in uniques), "each unique ring once a round in end cities", {u: ec[u] for u in uniques})
    r(*(f"ardanborn ring release {u}" for u in uniques))
    pl = fillchests("chests/igloo_chest", 3, "palantir")
    prop(pl["palantir"] / 1500, .10, 1500, f"Palantír in igloos ({pl['palantir']})")
    se = fillchests("chests/stronghold_corridor", 2, "stone_of_erech")
    prop(se["stone_of_erech"] / 1000, .20, 1000, f"Stone of Erech in strongholds ({se['stone_of_erech']})")
    k = 80
    for _ in range(k):
        mob("elder_guardian", hp=1, max=1)
        r(f"damage @e[tag=v,limit=1] 1000 minecraft:player_attack by {P}")
    nap(1.5)
    gh = drops("horn_of_ulumuri")
    prop(gh / k, .15, k, f"Horn from elder guardians ({gh} of {k})")
    r("kill @e[type=item]", "kill @e[type=elder_guardian]", f"clear {P}")
summary()
