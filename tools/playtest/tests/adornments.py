# Adornments: the screen, wearing, death, effects and loot.
from playtest import *

setup()
heritage("human")
r("gamerule keep_inventory true", f"attribute {P} minecraft:max_health base set 20", f"effect clear {P}")
X = {"circlet": 0, "necklace": 2, "back": 4, "belt": 6, "token": 8}
IT = {"necklace": "white_gem_of_arwen", "back": "quiver_of_legolas", "belt": "belt_of_boromir"}
T, H = 159, 340  # screen rows: the adornment slots, and the hotbar


def worn(slot_name):
    return bool(re.search(r"(?i)passed", r(f'execute if data entity {P} BukkitValues."ardanborn:adornment_{slot_name}"')))


def inv():
    """Adornments (built on nautilus shells) in the tester's inventory."""
    return num(r(f"clear {P} minecraft:nautilus_shell 0"), r"Found (\d+)", int) or 0


def at(column, y):
    xdo(f"mousemove {281 + 36 * column} {y}")
    nap(.35)


def cl(column, y):
    at(column, y)
    xdo("click 1")
    nap(.5)


def shift_cl(column, y):
    at(column, y)
    xdo("keydown shift")
    nap(.2)
    xdo("click 1")
    nap(.2)
    xdo("keyup shift")
    nap(.5)


def opens():
    r(f"execute as {P} run adornments")
    nap(1.2)


def shut():
    xdo("key Escape")
    nap(.8)


def bare():
    opens()
    for column in X.values():
        shift_cl(column, 159)
    shut()
    r(f"clear {P}")
    ok(not any(worn(s) for s in X), "stripped")


def wearit(item):
    bare()
    r(f"ardanborn give {P} {item}")
    nap(.3)
    xdo("key 1")
    face(0, -40)
    rc()
    nap(.5)
    ok(inv() == 0, f"right-click puts on {item}")


def found(output):
    """The count in a "clear ... 0" query, or None if none were found."""
    return num(output, r"Found (\d+)", int)


if section("screen"):
    bare()
    for s in ("necklace", "back", "belt"):
        r(f"ardanborn give {P} {IT[s]}")
    opens()
    cl(0, H)
    cl(X["necklace"], T)
    ok(worn("necklace") and inv() == 2, "click on")
    cl(1, H)
    cl(X["necklace"], T)
    ok(worn("necklace") and not worn("back") and inv() == 2, "wrong slot refused")
    cl(X["back"], T)
    ok(worn("back") and inv() == 1, "back on")
    shift_cl(2, H)
    ok(worn("belt") and inv() == 0, "shift-click on")
    shift_cl(X["belt"], T)
    ok(not worn("belt") and inv() == 1, "shift-click off")
    at(X["belt"], T)
    xdo("key 5")
    nap(.5)
    ok(not worn("belt"), "empty hotbar key does nothing")
    shut()
    r(f"clear {P}")
    r(f"ardanborn give {P} {IT['belt']}")
    opens()
    at(X["belt"], T)
    xdo("key 1")
    nap(.5)
    ok(worn("belt") and inv() == 0, "number key on")
    xdo("key f")
    nap(.5)
    ok(not worn("belt") and inv() == 1, "off-hand swap off")
    xdo("key f")
    nap(.5)
    ok(worn("belt") and inv() == 0, "off-hand swap on")
    cl(3, T)
    shift_cl(0, T)
    ok(inv() == 0 and "pane" not in r(f"clear {P} *[custom_data~{{}}] 0"), "fillers stay")
    at(X["belt"], T)
    xdo("key q")
    nap(.6)
    shut()
    ok(not worn("belt"), "Q drops it")
    d = cnt("@e[type=item]")
    ok(d + inv() == 1, "and it exists once", f"ground {d}")
    r("kill @e[type=item]")
    r(f"clear {P}", f"ardanborn give {P} {IT['belt']}")
    opens()
    cl(0, H)
    cl(X["belt"], T)
    shut()
    ok(worn("belt") and inv() == 0, "closed")
    opens()
    shut()
    ok(worn("belt") and worn("back") and worn("necklace"), "kept after reopening")
    r(f"ardanborn give {P} {IT['belt']}")
    xdo("key 1")
    face(0, -40)
    rc()
    ok(inv() == 1, "right-click refused when the slot is full")
    r(f"clear {P}")
    opens()
    cl(0, 225)
    shut()

if section("full inventory"):
    for i in range(9):
        r(f"item replace entity {P} hotbar.{i} with stone 64")
    for i in range(27):
        r(f"item replace entity {P} inventory.{i} with stone 64")
    opens()
    shift_cl(X["belt"], T)
    ok(worn("belt"), "shift-click off refused")
    shut()
    r(f"clear {P}")

if section("button"):
    xdo("key e")
    nap(.8)
    xdo("mousemove 574 145")
    nap(.4)
    xdo("key 5")
    xdo("key q")
    xdo("key f")
    nap(.4)
    xdo("keydown shift")
    xdo("key q")
    xdo("keyup shift")
    nap(.4)
    ok("Found" not in r(f"clear {P} minecraft:armor_stand 0") and cnt("@e[type=item]") == 0, "button cannot be taken")
    xdo("click 1")
    nap(1)
    cl(X["belt"], T)
    ok(not worn("belt"), "button opens the screen")
    cl(X["belt"], T)
    shut()
    ok(worn("belt"), "put back")

if section("death"):
    r("gamerule keep_inventory true")
    r(f"kill {P}")
    nap(3)
    ok(worn("necklace") and worn("back") and worn("belt"), "kept with keep_inventory")
    r("gamerule keep_inventory false", "kill @e[type=item]", f"clear {P}", f"tp {P} 0.5 -60 20.5")
    nap(.5)
    r(f"kill {P}")
    nap(.4)
    g = cnt("@e[type=item]")
    nap(2.5)
    ok(not worn("necklace") and not worn("back") and not worn("belt"), "dropped without it")
    ok(g + inv() == 3, "three dropped, once each", f"ground {g} inv {inv()}")
    r("kill @e[type=item]", f"clear {P}", "gamerule keep_inventory true")
    here()

if section("White Gem"):
    wearit("white_gem_of_arwen")
    for e in ("darkness", "blindness", "weakness"):
        r(f"effect clear {P}", f"effect give {P} minecraft:{e} 100 0")
        nap(.3)
        near(num(ev(P, e), r"duration: (\d+)") or 0, 995, f"{e} halved", .02)
    r(f"effect clear {P}", f"effect give {P} minecraft:slowness 100 0")
    nap(.3)
    near(num(ev(P, "slowness"), r"duration: (\d+)") or 0, 1995, "slowness is not", .02)
    r(f"effect clear {P}", f"effect give {P} minecraft:weakness infinite 0")
    nap(.3)
    ok("duration: -1" in ev(P, "weakness"), "infinite is left alone")
    r(f"effect clear {P}")
    for on in (1, 0):
        if not on:
            bare()
        r(f"item replace entity {P} weapon.offhand with air", f"ardanborn give {P} ring_nine")
        r(f"item replace entity {P} weapon.offhand from entity {P} hotbar.0", f"item replace entity {P} hotbar.0 with air")
        xdo("key 1")
        face(0, -40)
        rc()
        nap(1.5)
        a = pdc("shadow") or 0
        nap(10)
        b = pdc("shadow") or 0
        near((b - a) / 10, .4125 if on else .55, "Shadow 25% slower" if on else "Shadow unchanged without it", .12)
        r(f"item replace entity {P} weapon.offhand with air", f"clear {P}")
        nap(2)

if section("Emeralds"):
    wearit("emeralds_of_girion")
    r(f"tp {P} 0.5 -60 0.5 0 10",
      'summon villager 0.5 -60 2.5 {Tags:["vl"],NoAI:1b,VillagerData:{profession:"minecraft:librarian",level:5,'
      'type:"minecraft:plains"},Offers:{Recipes:[{buy:{id:"minecraft:emerald",count:20},sell:{id:"minecraft:diamond",count:1},'
      'maxUses:99,priceMultiplier:0.05f}]}}')
    nap(.6)
    xdo("click 3")
    nap(1.2)
    sp = r("data get entity @e[tag=vl,limit=1] Offers.Recipes[0].specialPrice")
    ok(sp.endswith("-3"), "20 emeralds become 17", sp)
    subprocess.run([str(TOOLS / "shot"), "/tmp/adornments-trade.png"])
    shut()
    nap(.5)
    sp = r("data get entity @e[tag=vl,limit=1] Offers.Recipes[0].specialPrice")
    ok(sp.endswith(": 0") or re.search(r"(?i)no elements|Found no", sp), "price forgotten on close", sp)
    r("kill @e[tag=vl]")
    r(f"clear {P}", f"item replace entity {P} hotbar.0 with netherite_pickaxe[unbreakable={{}}]",
      f"effect give {P} haste infinite 4 true", f"tp {P} 0.5 -60 0.5 0 60", "kill @e[type=item]")
    xdo("key 1")
    n = 0
    for _ in range(60):
        r("setblock 0 -60 1 emerald_ore")
        nap(.1)
        xdo("mousedown 1")
        nap(.55)
        xdo("mouseup 1")
        if re.search(r"(?i)passed", r("execute if block 0 -60 1 air")):
            n += 1
    nap(1)
    r(f"tp @e[type=item] {P}")
    nap(2)
    e = found(r(f"clear {P} minecraft:emerald 0")) or 0
    prop((e - n) / (n or 1), .25, n or 1, f"extra emeralds ({e} from {n} ores)")
    r(f'item replace entity {P} hotbar.0 with netherite_pickaxe[enchantments={{"minecraft:silk_touch":1}}]', f"clear {P} emerald")
    for _ in range(8):
        r("setblock 0 -60 1 emerald_ore")
        nap(.1)
        xdo("mousedown 1")
        nap(.6)
        xdo("mouseup 1")
    r(f"tp @e[type=item] {P}")
    nap(1.5)
    ok("Found" not in r(f"clear {P} minecraft:emerald 0"), "none with Silk Touch")
    r(f"effect clear {P}", "setblock 0 -60 1 air")

if section("Quiver"):
    wearit("quiver_of_legolas")
    r(f"clear {P}", f"item replace entity {P} hotbar.0 with bow[unbreakable={{}}]", f"give {P} arrow 64")
    xdo("key 1")
    face(0, -60)
    shots = 40
    for _ in range(shots):
        xdo("mousedown 3")
        nap(1.15)
        xdo("mouseup 3")
        nap(.15)
    nap(.5)
    left = found(r(f"clear {P} minecraft:arrow 0")) or 0
    flying = cnt("@e[type=arrow]")
    prop(1 - (64 - left) / shots, .25, shots, f"arrows not spent (left {left})")
    pick = 0
    while "Added" in r("execute as @e[type=arrow,nbt={pickup:2b},limit=1,tag=!c] run tag @s add c"):
        pick += 1
    ok(pick == shots - (64 - left) or flying < shots, "returned arrows cannot be picked up", f"{pick} of {flying}")
    r("kill @e[type=arrow]")
    r(f'item replace entity {P} hotbar.0 with bow[enchantments={{"minecraft:infinity":1}}]', f"clear {P} arrow", f"give {P} arrow 1")
    for _ in range(12):
        xdo("mousedown 3")
        nap(1.15)
        xdo("mouseup 3")
        nap(.15)
    ok("Found 1 " in r(f"clear {P} minecraft:arrow 0"), "Infinity gives no extra arrows")
    r("kill @e[type=arrow]")

if section("Sam's pack"):
    wearit("sams_pack")
    r(f"clear {P}", f"give {P} cooked_beef 64", f"effect give {P} hunger 4 255 true")
    nap(5)
    xdo("key 1")
    face(0, -60)
    r(f"effect give {P} hunger 1 255 true")
    nap(2)
    meals = 30
    for _ in range(meals):
        r(f"effect give {P} hunger 6 255 true")
        nap(6.3)
        eat()
    cb = found(r(f"clear {P} minecraft:cooked_beef 0")) or 0
    print(f"  left {cb} of 64 after {meals} meals")
    prop(1 - (64 - cb) / meals, .2, meals, "cooked food not used up")
    r(f"clear {P}", f"give {P} bread 5")
    for _ in range(3):
        r(f"effect give {P} hunger 6 255 true")
        nap(6.3)
        eat()
    ok("Found 2 " in r(f"clear {P} minecraft:bread 0"), "bread is always used up")
    r(f"clear {P}", f"give {P} cooked_chicken 9")


    def saturation():
        return num(r(f"data get entity {P} foodSaturationLevel"), r"([\d.]+)f")


    def food_level():
        return num(r(f"data get entity {P} foodLevel"), r": (\d+)$", int)


    for on in (1, 0):
        if not on:
            bare()
        r(f"clear {P}", f"give {P} cooked_chicken 9")
        r(f"effect clear {P}")
        r(f"effect give {P} saturation 1 20 true")
        nap(1.5)
        for _ in range(60):
            if (food_level() or 0) <= 14 and (saturation() or 0) == 0:
                break
            r(f"effect give {P} hunger 1 60 true")
            nap(1.1)
        nap(1)
        f, s = food_level(), saturation()
        xdo("key 1")
        face(0, -60)
        eat()
        near((saturation() or 0) - (s or 0), 10.8 if on else 7.2,
             "50% more saturation" if on else "saturation unchanged without it", .08)
        print(f"  food {f} -> {food_level()}")

if section("Belt of Boromir"):
    r(f"effect clear {P}")
    wearit("belt_of_boromir")
    r(f"attribute {P} minecraft:max_health base set 400", f"effect give {P} instant_health 1 20")
    nap(1)
    near(hurt(20, "generic"), 20, "above half: full damage")
    r(f"effect clear {P}", f"damage {P} 250 minecraft:generic")
    near(hurt(20, "generic"), 17, "below half: 15% less")

if section("Sheath-belt"):
    r(f"effect give {P} instant_health 1 20")
    wearit("sheath_belt_of_anduril")
    r(f"clear {P}", f"item replace entity {P} hotbar.0 with diamond_sword")
    mob("husk", z=2.5)
    xdo("key 1")
    r(f"tp {P} 0.5 -60 0.5 0 10")
    nap(.5)
    for _ in range(60):
        xdo("click 1")
        nap(.75)
    dm = num(r(f'data get entity {P} Inventory[{{Slot:0b}}].components."minecraft:damage"'), r": (\d+)", int) or 0
    prop(dm / 60, .5, 60, f"sword wear ({dm} of 60)")
    r("kill @e[tag=v]")

if section("loot"):
    bare()
    r("kill @e[type=item]", f"tp {P} 0.5 -60 0.5", "gamerule max_block_modifications 100000")
    def chests(table, rounds):
        """Adornments from rounds of 500 chests of a loot table."""
        total = 0
        for _ in range(rounds):
            r(f'fill 8 -60 8 17 -51 12 chest{{LootTable:"minecraft:{table}"}}')
            r("fill 8 -60 8 17 -51 12 air destroy")
            nap(1)
            total += cnt('@e[type=item,nbt={Item:{id:"minecraft:nautilus_shell",components:{"minecraft:custom_data":{}}}}]')
            r("kill @e[type=item]")
        return total


    for table, p, rounds in (("chests/desert_pyramid", .20, 2), ("chests/end_city_treasure", .20, 2),
                             ("chests/ancient_city", .20, 2), ("chests/simple_dungeon", .10, 2),
                             ("chests/village/village_plains_house", .10, 2), ("chests/abandoned_mineshaft", .10, 2),
                             ("chests/nether_bridge", .10, 2)):
        got = chests(table, rounds)
        prop(got / (500 * rounds), p, 500 * rounds, f"{table} ({got})")
    ok(chests("chests/spawn_bonus_chest", 1) == 0, "none in the bonus chest")
    for kind, p, kills, nbt in (("elder_guardian", .50, 120, ""), ("wither_skeleton", .02, 400, ""),
                                ("evoker", .12, 200, ""), ("pillager", .10, 300, ",PatrolLeader:1b"),
                                ("pillager", 0, 100, ""), ("vindicator", .05, 300, ""), ("breeze", .05, 300, ""),
                                ("skeleton", 0, 100, "")):
        for _ in range(kills):
            mob(kind, hp=1, max=1, nbt=nbt)
            r(f"damage @e[tag=v,limit=1] 1000 minecraft:player_attack by {P}")
        nap(1.5)
        got = cnt('@e[type=item,nbt={Item:{id:"minecraft:nautilus_shell",components:{"minecraft:custom_data":{}}}}]') + inv()
        if p:
            prop(got / kills, p, kills, f"{kind}{' leader' if nbt else ''} ({got} of {kills})")
        else:
            ok(got == 0, f"{kind} not leading a patrol: none ({got} of {kills})")
        r("kill @e[type=item]", f"kill @e[type={kind}]", f"clear {P}", "kill @e[type=vex]")
    # Skeleton horsemen: a skeleton riding a skeleton horse.
    kills = 150
    for _ in range(kills):
        r("kill @e[tag=v]")
        r('summon skeleton_horse 0.5 -60 4.5 {Tags:["v"],NoAI:1b,Silent:1b,Passengers:[{id:"minecraft:skeleton",'
          'Tags:["v","rider"],NoAI:1b,Silent:1b,Health:1f}]}')
        r(f"damage @e[tag=rider,limit=1] 1000 minecraft:player_attack by {P}")
    nap(1.5)
    got = cnt('@e[type=item,nbt={Item:{id:"minecraft:nautilus_shell",components:{"minecraft:custom_data":{}}}}]') + inv()
    prop(got / kills, .15, kills, f"skeleton horsemen ({got} of {kills})")
    r("kill @e[type=item]", "kill @e[tag=v]")
    r(f"clear {P}")
summary()
