# The Apothecary and the Herbalist's new power, the Bridle of Asfaloth and the Map of Moon-letters. About 5 minutes.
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


set_class("herbalist")
n = 30
got, n = harvest(n)
ok(n >= 20 and abs(got - 1.5 * n) <= 3.5 * math.sqrt(n * .25), "Herbalist: ripe wheat gives 1.5 each", f"{got} from {n}")
set_class("warrior")
got, n = harvest(10)
ok(n > 0 and got == n, "anyone else: 1 each", f"{got} from {n}")
r("setblock 0 -60 2 air", "setblock 0 -61 2 grass_block")

# ------------------------------------------------------------------ Bridle of Asfaloth
sect("Bridle of Asfaloth")
here()
horse()
hold("bridle_of_asfaloth")
r(f"item replace entity @e[tag=h,limit=1] saddle from entity {P} hotbar.0")
nap(1.5)
speed = r("attribute @e[tag=h,limit=1] minecraft:movement_speed modifier value get ardanborn:bridle_of_asfaloth_speed")
jump = r("attribute @e[tag=h,limit=1] minecraft:jump_strength modifier value get ardanborn:bridle_of_asfaloth_jump")
ok("0.15" in speed, "bridled horse +15% speed", speed)
ok("0.2" in jump, "bridled horse +20% jump", jump)
r("item replace entity @e[tag=h,limit=1] saddle with saddle")
nap(1.5)
speed = r("attribute @e[tag=h,limit=1] minecraft:movement_speed modifier value get ardanborn:bridle_of_asfaloth_speed")
ok("0.15" not in speed, "plain saddle: no bonus", speed)
unhorse()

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
