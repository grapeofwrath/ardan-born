# The classes under the full moon: Night-watch, Hunter's Moon, Moonlit Harvest and Wild Allies' pack. About 4 minutes.
from playtest import *

setup()
FULL = "18000"  # day 0, at night: a full moon
GIBBOUS = "42000"  # day 1, at night: no full moon
r("gamerule advance_time false")

# ------------------------------------------------------------------ Night-watch
sect("Night-watch")
set_class("warrior")
here()
hold("")
for time, want, name in ((FULL, 20, "full moon"), (GIBBOUS, 15, "another moon")):
    r(f"time set {time}")
    v1("husk")
    near(hit(10), want, f"First Strike under {name}")
# Cleave: a second husk beside the first takes the whole blow under the full moon.
r(f"time set {FULL}")
v1("husk")
r('summon husk 1.5 -60 4.5 {Tags:["w"],NoAI:1b,Health:1000f,attributes:[{id:"minecraft:max_health",base:1000},'
  '{id:"minecraft:armor",base:0}]}')
hold("minecraft:iron_sword")
nap(.3)
w = hp("@e[tag=w,limit=1]")
main = hit(10)
nap(.3)
near(w - hp("@e[tag=w,limit=1]"), main, "Cleave deals full damage under the full moon")
r("kill @e[tag=w]")
hold("")

# ------------------------------------------------------------------ Hunter's Moon
sect("Hunter's Moon")
set_class("ranger")
here()
for time, want, name in ((FULL, 14, "full moon"), (GIBBOUS, 12, "another moon")):
    r(f"time set {time}")
    v1("husk")
    arrow(10)
    nap(.6)
    near(hit(10), want, f"Hunt Prey under {name}")
r(f"time set {FULL}")
v1("husk")
arrow(10)
d = num(r('data get entity @e[tag=v,limit=1] active_effects[{id:"minecraft:glowing"}].duration'), r"data: (\d+)", int)
ok(d is not None and d > 1300, "the mark glows twice as long", d)

# ------------------------------------------------------------------ Moonlit Harvest
sect("Moonlit Harvest")
set_class("cleric")
r(f"time set {FULL}")


def herbs_from_grass(n):
    """Healing Herbs from n short grass broken by the client."""
    r(f"clear {P}", "kill @e[type=item]", f"tp {P} 0.5 -60 0.5 0 29")
    nap(.4)
    for _ in range(n):
        r("setblock 0 -61 2 grass_block", "setblock 0 -60 2 short_grass")
        nap(.2)
        xdo("click 1")
        nap(.3)
    # Herbs dropped in one place merge into stacks, so add up the stacks.
    out = r('execute as @e[type=item,name="Healing Herbs"] run data get entity @s Item.count')
    return sum(int(c) for c in re.findall(r"data: (\d+)", out))


n = 60
got = herbs_from_grass(n)
ok(got > 0, "grass gives Healing Herbs under the full moon", got)
prop(got / n, 0.15, n, "about 15% of the time")
r(f"time set {GIBBOUS}")
ok(herbs_from_grass(20) == 0, "and none under another moon")
r("kill @e[type=item]", "setblock 0 -60 2 air", "setblock 0 -61 2 grass_block")

# ------------------------------------------------------------------ Wild Allies
sect("Wild Allies under the full moon")
set_class("beastfriend")
here()
r(f"time set {FULL}", "kill @e[type=!player]")
mob("husk")
r("summon wolf 3.5 -60 2.5")
nap(.5)
hit(10)
nap(1)
ok(cnt("@e[type=wolf]") == 4, "three come though a wild wolf is near", cnt("@e[type=wolf]"))
nap(30)
ok(cnt("@e[type=wolf]") == 4, "and they stay past 20 seconds", cnt("@e[type=wolf]"))
nap(12)
ok(cnt("@e[type=wolf]") == 1, "and leave after 40", cnt("@e[type=wolf]"))
r("kill @e[type=!player]")

r("time set noon", "gamerule advance_time true")
set_class("cleric")
summary()
