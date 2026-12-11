# The full moon: the Fisherman's books (Déagol's Luck), the Smith's forging (Smith's Mark), and the anvil that keeps
# moonlit levels. About 12 minutes.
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


FISHER = {"protection", "fire_protection", "feather_falling", "projectile_protection", "blast_protection",
          "respiration", "frost_walker", "thorns", "soul_speed", "swift_sneak", "impaling", "loyalty", "riptide",
          "lure", "luck_of_the_sea", "unbreaking"}
SMITH = {"efficiency", "fortune", "unbreaking", "sharpness", "smite", "bane_of_arthropods", "knockback",
         "fire_aspect", "sweeping_edge", "looting", "lunge", "density", "breach", "wind_burst", "power", "punch",
         "quick_charge", "piercing"}


def above_max(text):
    """The enchantments in this data above their vanilla maximum."""
    return [k for k, v in re.findall(r'"minecraft:(\w+)": (\d+)', text) if int(v) > MAX.get(k, 99)]


def fish(n, time):
    """n real catches at this time of day; the enchanted books caught, the above-max enchantments among them, and
    the catch on which each moonlit book came (by the night's count kept on the player)."""
    r(f"clear {P}", "kill @e[type=fishing_bobber]", "gamerule advance_time false", f"time set {time}")
    r(f"item replace entity {P} hotbar.0 with fishing_rod[enchantments={{lure:3,unbreaking:3}}]",
      f"item replace entity {P} weapon.offhand with tropical_fish 64")
    xdo("key 1")
    came, counted = [], pdc("moonlit_book_count") or 0
    for i in range(n):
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
        now_counted = pdc("moonlit_book_count") or 0
        if now_counted != counted:  # on a new night the count starts again from 0
            if now_counted > 0:
                came.append(i + 1)
            counted = now_counted
    r(f"tp @e[type=item,distance=..30] {P}")
    nap(1.5)
    books, moonlit = 0, []
    for i in range(36):
        # RCON shortens long data with "...": ask for the book's enchantments alone.
        if "enchanted_book" not in r(f"data get entity {P} Inventory[{i}].id"):
            continue
        books += 1
        moonlit += above_max(r(f'data get entity {P} Inventory[{i}].components."minecraft:stored_enchantments"'))
    return books, moonlit, came


pool()
# A full moon (day % 8 == 0) not fished before: the night's count is kept on the player.
day = 24000 * 8 * random.randint(100, 10000)  # within /time set's int range
n = 30
books, moonlit, came = fish(n, day + 14000)
print(f"  books {books}, moonlit {moonlit}, on catches {came}")
ok(len(moonlit) == 2, "two moonlit books every full moon", f"{moonlit} of {books} books")
# 8 fish catches; treasure and junk don't count, so allow a few of those between.
ok(len(came) == 2 and came[0] <= 11 and came[1] - came[0] <= 11, "each within 8 fish catches", f"on catches {came}")
ok(all(e in FISHER for e in moonlit), "only the Fisherman's enchantments", str(moonlit))
ok((pdc("moonlit_book_count") or 0) == 2, "the night's count is 2", str(pdc("moonlit_book_count")))
rest = n - 2
prop((books - 2) / rest, 0.10 + 0.017 * 0.9, rest, "other catches: about 10% are ordinary books")

# A second full moon, to see more of the table.
books, moonlit2, came = fish(22, day + 24000 * 8 + 14000)
ok(len(moonlit2) == 2, "two again the next full moon", f"{moonlit2} on catches {came}")
ok(all(e in FISHER for e in moonlit2), "only the Fisherman's enchantments", str(moonlit2))

books, moonlit, came = fish(20, day + 24000 + 14000)  # the next night: waning gibbous
ok(not moonlit, "no above-max books off the full moon", f"{books} books")

# ------------------------------------------------------------------ the Smith's full moon
sect("smith")
r("fill -8 -63 4 8 -62 20 dirt", "fill -8 -61 4 8 -61 20 grass_block", "kill @e[type=item]")
set_class("smith")
r(f"tp {P} 0.5 -60 0.5 0 35")
nap(.3)


def forge(grid):
    """Crafts at a real crafting table from 9 item ids (None for empty), taking the result by a plain click.
    Returns the enchantments of what was made."""
    kinds = list(dict.fromkeys(g for g in grid if g))
    r(f"clear {P}", "setblock 0 -60 2 crafting_table", f"tp {P} 0.5 -60 0.5 0 35")
    for k in kinds:
        r(f"give {P} {k} {grid.count(k)}")
    nap(.4)
    xdo("key 9")
    nap(.2)
    xdo("click 3")
    nap(.8)
    for h, k in enumerate(kinds):
        hx = 285 + 36 * h
        xdo(f"mousemove {hx} 374 click 1")
        nap(.2)
        for i, g in enumerate(grid):
            if g == k:
                xdo(f"mousemove {331 + 36 * (i % 3)} {126 + 36 * (i // 3)} click 3")
                nap(.15)
        xdo(f"mousemove {hx} 374 click 1")
        nap(.2)
    nap(.3)
    xdo("mousemove 513 160 click 1")
    nap(.4)
    xdo("mousemove 573 374 click 1")
    nap(.3)
    xdo("key Escape")
    nap(.4)
    out = r(f'data get entity {P} Inventory[{{Slot:8b}}].components."minecraft:enchantments"')
    r(f"clear {P}", "setblock 0 -60 2 air")
    return out


D, S, T = "diamond", "stick", "string"
RECIPES = {
    "pickaxe": ([D, D, D, None, S, None, None, S, None], {"efficiency", "fortune", "unbreaking"}),
    "sword": ([None, D, None, None, D, None, None, S, None],
              {"sharpness", "smite", "bane_of_arthropods", "knockback", "unbreaking", "fire_aspect",
               "sweeping_edge", "looting"}),
    "bow": ([None, S, T, S, None, T, None, S, T], {"power", "punch", "unbreaking"}),
}
night = day + 24000 * 8 * 5  # full moons not yet forged under
seen = {}
for name, (grid, fits) in RECIPES.items():
    got = []
    for _ in range(3):
        r(f"time set {night + 14000}")
        night += 24000 * 8
        for _ in range(2):
            got += above_max(forge(grid))
    seen[name] = got
    ok(len(got) >= 6, f"{name}: six moonlit, two a night", str(got))
    ok(all(e in fits for e in got), f"{name}: only what fits it from the Smith's table", str(got))
    ok(all(e in SMITH for e in got), f"{name}: never the Fisherman's", str(got))
    print(f"  {name}: {got}")

r(f"time set {night + 14000}")
out = forge([None, None, S, None, S, T, S, None, T])
ok(not above_max(out), "a fishing rod is no longer the Smith's", out)
r(f"time set {night + 14000}")
out = forge([D, D, D, None, S, None, None, S, None])
ok(above_max(out), "control: a pickaxe the same night is", out)

r(f"clear {P}", "gamerule advance_time true", "time set noon")
set_class("herbalist")
summary()
