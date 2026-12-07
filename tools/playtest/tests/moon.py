# The Fisherman's full moon (Déagol's Luck) and the anvil that keeps moonlit levels. About 10 minutes.
import random

from playtest import *

setup()

# What the plugin counts as above max, for the books caught.
MAX = {"efficiency": 5, "sharpness": 5, "power": 5, "quick_charge": 3, "impaling": 5, "density": 5, "lunge": 3,
       "lure": 3, "protection": 4, "unbreaking": 3, "smite": 5, "bane_of_arthropods": 5, "knockback": 2,
       "punch": 2, "piercing": 4, "loyalty": 3, "breach": 4, "luck_of_the_sea": 3, "fire_protection": 4,
       "feather_falling": 4, "projectile_protection": 4, "fire_aspect": 2, "sweeping_edge": 3, "riptide": 3,
       "wind_burst": 3, "blast_protection": 4, "respiration": 3, "frost_walker": 2, "fortune": 3, "looting": 3,
       "thorns": 3, "soul_speed": 3, "swift_sneak": 3}


def level():
    return num(r(f"xp query {P} levels"), r"has (\d+) experience levels", int)


def anvil(left, right):
    """Combines two items at a real anvil; the enchantments of what comes out, and the levels it cost."""
    r(f"clear {P}", "setblock 0 -60 2 anvil", f"tp {P} 0.5 -60 0.5 0 35", f"xp set {P} 100 levels")
    r(f"give {P} {left}", f"give {P} {right}")
    nap(0.4)
    xdo("key 9")
    nap(0.2)
    xdo("click 3")
    nap(0.8)
    slot(1)
    slot(2)
    nap(0.5)
    xdo("keydown shift mousemove 533 184 sleep 0.3 click 1 sleep 0.3 keyup shift")
    nap(0.4)
    xdo("key Escape")
    nap(0.4)
    out = r(f"data get entity {P} Inventory[0].components")
    cost = 100 - (level() or 0)
    r("setblock 0 -60 2 air", f"clear {P}")
    return out, cost


def lvl(out, ench):
    return num(out, rf'"minecraft:{ench}": (\d+)', int)


# ------------------------------------------------------------------ anvil
sect("anvil")
out, cost = anvil("diamond_pickaxe", "enchanted_book[stored_enchantments={efficiency:8}]")
ok(lvl(out, "efficiency") == 8, "an Efficiency VIII book gives Efficiency VIII", out)
ok(0 < cost <= 39, "and costs at most 39", f"cost {cost}")
out, cost = anvil("diamond_pickaxe[repair_cost=63]", "enchanted_book[stored_enchantments={protection:7,thorns:8}]")
ok(lvl(out, "efficiency") is None and lvl(out, "thorns") is None, "a book that doesn't fit gives nothing", out)
out, cost = anvil("diamond_pickaxe[repair_cost=63]", "enchanted_book[stored_enchantments={efficiency:9}]")
ok(lvl(out, "efficiency") == 9 and cost == 39, "a well-worked pickaxe is never too expensive", f"{out}, cost {cost}")
out, _ = anvil("diamond_sword[enchantments={sharpness:8}]", "enchanted_book[stored_enchantments={sharpness:5,looting:3}]")
ok(lvl(out, "sharpness") == 8 and lvl(out, "looting") == 3, "a moonlit sword keeps Sharpness VIII", out)
out, _ = anvil("diamond_sword[enchantments={sharpness:8}]", "diamond_sword[enchantments={sharpness:8}]")
ok(lvl(out, "sharpness") == 8, "two of VIII stay VIII", out)
out, _ = anvil("diamond_sword[enchantments={sharpness:5}]", "enchanted_book[stored_enchantments={sharpness:5}]")
ok(lvl(out, "sharpness") == 5, "two of V stay V, as vanilla", out)
out, cost = anvil("diamond_pickaxe[repair_cost=63]", "enchanted_book[stored_enchantments={efficiency:5}]")
ok(lvl(out, "efficiency") is None, "ordinary work is still too expensive", f"{out}, cost {cost}")

# ------------------------------------------------------------------ full-moon fishing
sect("full moon")
set_class("fisherman")


def pool():
    """Open water: the bobber, cast at pitch 5, lands about 8 blocks out, far from every edge."""
    r("fill -8 -60 -4 8 -50 3 air", "fill -8 -63 4 8 -61 20 water", "fill -8 -60 4 8 -50 20 air")


def fish(n, time):
    """n real catches at this time of day; the enchanted books caught, and how many are above max."""
    r(f"clear {P}", "kill @e[type=fishing_bobber]", "gamerule advance_time false", f"time set {time}")
    r(f"item replace entity {P} hotbar.0 with fishing_rod[enchantments={{lure:3,unbreaking:3}}]",
      f"item replace entity {P} weapon.offhand with tropical_fish 64")
    xdo("key 1")
    for _ in range(n):
        r(f"tp {P} 0.5 -60 2.5 0 5")
        nap(.3)
        xdo("click 3")
        nap(1)
        for _ in range(400):
            y = num(r("data get entity @e[type=fishing_bobber,limit=1] Pos[1]"), r"data: (-?[\d.]+)d")
            if y is not None and y < -60.35:
                break
            nap(.05)
        xdo("click 3")
        nap(1.2)
    r(f"tp @e[type=item,distance=..30] {P}")
    nap(1.5)
    books = above = 0
    for i in range(36):
        # RCON shortens long data with "...": ask for the book's enchantments alone.
        if "enchanted_book" not in r(f"data get entity {P} Inventory[{i}].id"):
            continue
        books += 1
        stored = r(f'data get entity {P} Inventory[{i}].components."minecraft:stored_enchantments"')
        if any(int(v) > MAX.get(k, 99) for k, v in re.findall(r'"minecraft:(\w+)": (\d+)', stored)):
            above += 1
    return books, above


pool()
# A full moon (day % 8 == 0) not fished before: the night's count is kept on the player.
day = 24000 * 8 * random.randint(100, 10000)  # within /time set's int range
n = 60
books, above = fish(n, day + 14000)
prop(books / n, 0.10 + 0.017 * 0.9, n, "full moon: about 10% of catches are books")
counted = pdc("moonlit_book_count") or 0
ok(above <= 2, "at most two above-max books a night", f"{above} above max of {books}")
ok(counted == above, "each above-max book counts toward the night", f"counted {counted}, caught {above}")
print(f"  books {books}, above max {above}")

books, above = fish(25, day + 24000 + 14000)  # the next night: waning gibbous
ok(above == 0, "no above-max books off the full moon", f"{books} books")

r("fill -8 -63 4 8 -62 20 dirt", "fill -8 -61 4 8 -61 20 grass_block", f"clear {P}",
  "gamerule advance_time true", "time set noon")
set_class("herbalist")
summary()
