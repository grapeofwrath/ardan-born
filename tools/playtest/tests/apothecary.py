# The Apothecary and the Cleric's Bountiful Harvest, the Bridle of Asfaloth and the Map of Moon-letters. About 5 minutes.
from playtest import *

setup()
r("gamerule keep_inventory true", f"effect clear {P}")
STAND = "3 -60 3"


def count(item):
    return num(r(f"clear {P} minecraft:{item} 0"), r"Found (\d+)", int) or 0


def brews(n):
    """Brews n times in a stand whose brewer is the tester; how many times the nether wart was kept."""
    r(f"setblock {STAND} air", f"setblock {STAND} brewing_stand")
    r(f'data merge block {STAND} {{PublicBukkitValues:{{"ardanborn:brewer":"{uuid}"}}}}')
    kept = 0
    for _ in range(n):
        water = ",".join(f'{{Slot:{s}b,id:"minecraft:potion",count:1,components:{{"minecraft:potion_contents":'
                         f'{{potion:"minecraft:water"}}}}}}' for s in range(3))
        r(f'data merge block {STAND} {{Fuel:20b,Items:[{water},{{Slot:3b,id:"minecraft:nether_wart",count:10}}]}}')
        nap(.15)
        r(f"data merge block {STAND} {{BrewTime:1s}}")
        nap(.3)
        left = num(r(f"data get block {STAND} Items[{{Slot:3b}}].count"), r"data: (\d+)", int)
        if left == 10:
            kept += 1
    return kept


uuid = num(r(f"data get entity {P} UUID"), r"(\[I; ?[-\d, ]+\])", str)
# The stand keeps the brewer as a string UUID, as Java prints it.
ints = [int(x) for x in re.findall(r"-?\d+", uuid)]
hexed = "".join(f"{(v & 0xffffffff):08x}" for v in ints)
uuid = f"{hexed[:8]}-{hexed[8:12]}-{hexed[12:16]}-{hexed[16:20]}-{hexed[20:]}"

# ------------------------------------------------------------------ Sparing Hand
sect("Sparing Hand")
set_class("apothecary")
n = 45
k = brews(n)
prop(k / n, 1 / 3, n, "Apothecary keeps the ingredient 1 in 3")
set_class("warrior")
ok(brews(10) == 0, "anyone else uses it up")
r(f"setblock {STAND} air")

# ------------------------------------------------------------------ Moon-brewed
sect("Moon-brewed")


def moon_brew():
    """Brews awkward potions with blaze powder in a stand whose brewer is the tester; the first potion's contents."""
    r(f"setblock {STAND} air", f"setblock {STAND} brewing_stand")
    r(f'data merge block {STAND} {{PublicBukkitValues:{{"ardanborn:brewer":"{uuid}"}}}}')
    awkward = ",".join(f'{{Slot:{s}b,id:"minecraft:potion",count:1,components:{{"minecraft:potion_contents":'
                       f'{{potion:"minecraft:awkward"}}}}}}' for s in range(3))
    r(f'data merge block {STAND} {{Fuel:20b,Items:[{awkward},{{Slot:3b,id:"minecraft:blaze_powder",count:1}}]}}')
    nap(.15)
    r(f"data merge block {STAND} {{BrewTime:1s}}")
    nap(.3)
    return r(f'data get block {STAND} Items[{{Slot:0b}}].components."minecraft:potion_contents"')


set_class("apothecary")
r("gamerule advance_time false", "time set 18000")  # day 0: a full moon
c = moon_brew()
amp = num(r(f'data get block {STAND} Items[{{Slot:0b}}].components."minecraft:potion_contents".custom_effects[0].amplifier'),
          r"data: (\d+)", int)
ok(amp == 2, "Strength III under the full moon and open sky", amp)
ok('custom_name: "strength"' in c, "and it keeps its name", c[:80])
r("time set 42000")  # day 1: waning gibbous
ok("custom_effects" not in moon_brew(), "not under another moon")
r("time set 18000", "setblock 3 -57 3 stone")
ok("custom_effects" not in moon_brew(), "not under a roof")
r("setblock 3 -57 3 air")
set_class("warrior")
ok("custom_effects" not in moon_brew(), "not for anyone else")
r(f"setblock {STAND} air", "time set noon", "gamerule advance_time true")

# ------------------------------------------------------------------ Bountiful Harvest
sect("Bountiful Harvest")


def harvest(n):
    """Wheat from n ripe crops broken by the client, and how many were broken."""
    r(f"clear {P}", f"tp {P} 0.5 -60 0.5 0 29")
    nap(.4)
    broken = 0
    for _ in range(n):
        r("setblock 0 -61 2 farmland", "setblock 0 -60 2 wheat[age=7]")
        nap(.4)
        xdo("click 1")
        nap(.4)
        if "wheat" not in r("execute if block 0 -60 2 wheat run say wheat"):
            broken += 1
    r(f"tp {P} 0.5 -60 2.5")
    nap(1.5)
    return count("wheat"), broken


set_class("cleric")
n = 30
got, n = harvest(n)
ok(n >= 20 and abs(got - 1.5 * n) <= 3.5 * math.sqrt(n * .25), "Cleric: ripe wheat gives 1.5 each", f"{got} from {n}")
set_class("warrior")
got, n = harvest(10)
ok(n > 0 and got == n, "anyone else: 1 each", f"{got} from {n}")
r("setblock 0 -60 2 air", "setblock 0 -61 2 grass_block")

# ------------------------------------------------------------------ Bridle of Asfaloth
sect("Bridle of Asfaloth")
here()
heritage("peredhil")
horse()
hold("bridle_of_asfaloth")
r(f"item replace entity @e[tag=h,limit=1] saddle from entity {P} hotbar.0")
nap(1.5)
speed = r("attribute @e[tag=h,limit=1] minecraft:movement_speed modifier value get ardanborn:bridle_of_asfaloth_speed")
jump = r("attribute @e[tag=h,limit=1] minecraft:jump_strength modifier value get ardanborn:bridle_of_asfaloth_jump")
ok("0.15" in speed, "bridled horse +15% speed", speed)
ok("0.2" in jump, "bridled horse +20% jump", jump)
r(f"ride {P} dismount")
heritage("human")
r(f"ride {P} mount @e[tag=h,limit=1]")
nap(1.5)
speed = r("attribute @e[tag=h,limit=1] minecraft:movement_speed modifier value get ardanborn:bridle_of_asfaloth_speed")
ok("0.15" not in speed, "not under anyone else", speed)
heritage("peredhil")
r(f"ride {P} mount @e[tag=h,limit=1]")
nap(1.5)
r("item replace entity @e[tag=h,limit=1] saddle with saddle")
nap(1.5)
speed = r("attribute @e[tag=h,limit=1] minecraft:movement_speed modifier value get ardanborn:bridle_of_asfaloth_speed")
ok("0.15" not in speed, "plain saddle: no bonus", speed)
unhorse()


def ford(ancestry):
    """Rides a bridled horse into a pool 9 deep for 6 seconds; whether the rider is still on, and the horse's height."""
    heritage(ancestry)
    # Built up from the ground: the flat world ends at -64.
    r("kill @e[tag=h]", "fill 18 -61 18 28 -51 28 glass", "fill 19 -60 19 27 -52 27 water")
    hold("bridle_of_asfaloth")
    r('summon horse 23.5 -60 23.5 {Tags:["h"],Tame:1b,Health:30f}',
      f"item replace entity @e[tag=h,limit=1] saddle from entity {P} hotbar.0",
      f"tp {P} 23.5 -59 23.5", f"ride {P} mount @e[tag=h,limit=1]")
    nap(6)
    on = "passed" in r(f"execute as {P} on vehicle if entity @s[tag=h]")
    y = num(r("data get entity @e[tag=h,limit=1] Pos[1]"), r"data: (-?[\d.]+)")
    r(f"ride {P} dismount", "kill @e[tag=h]", "fill 18 -61 18 28 -51 28 air", "fill 18 -61 18 28 -61 28 grass_block")
    here()
    return on, y


on, y = ford("human")
ok(on, "anyone kept on a bridled horse in deep water")
ok(y is not None and y > -57, "and the horse swims up", f"y {y}")
heritage("human")

# ------------------------------------------------------------------ Map of Moon-letters
sect("Map of Moon-letters")


def tracker():
    return r(f'data get entity {P} Inventory[{{Slot:0b}}].components."minecraft:lodestone_tracker"')


here()
r("time set noon")
hold("map_of_moon_letters")
rc()
ok("target" not in tracker(), "by day nothing is read")
r("time set 18000")
nap(.3)
rc()
nap(.5)
t = tracker()
ok("target" in t, "at night it points somewhere", t)
rc()
nap(.3)
ok(tracker() == t, "then rests (cooldown)")

summary()
