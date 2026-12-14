# Artifacts used by right-click, and the Arkenstone pickaxe.
from playtest import *

setup()
sect("artifacts")
bm = 0
for o in ("human", "great_eagle"):
    heritage(o)
    wear()
    here()
    since(bm, 46)
    mob("husk", z="6.5", nbt=",x:1")
    mob("husk", z="11.0", keep=True)
    r("execute as @e[tag=v] run data merge entity @s {NoAI:0b}",
      "execute as @e[tag=v] run attribute @s minecraft:movement_speed base set 0")
    hold("breath_of_manwe")
    face(0, -40)
    rc()
    bm = now()
    nap(1)
    has(P, "slow_falling", f"{o} Manwe slow fall")
    # A human throws only the near mob, past the far one; an Eagle throws both.
    p = [float(m.group(1)) for s in ("nearest", "furthest")
         if (m := re.search(r"data: ([\d.]+)", r(f"data get entity @e[tag=v,limit=1,sort={s}] Pos[2]")))]
    if o == "human":
        good = len(p) == 2 and abs(p[0] - 11) < .5 and p[1] > 12
    else:
        good = len(p) >= 1 and p[0] > 12
    ok(good, f"{o} Manwe reach", " ".join(str(x) for x in p))

for o in ("human", "teleri"):
    heritage(o)
    here()
    v1("husk", z="6.5")
    hold("net_of_the_havens")
    face(0, 5)
    ready()
    b = hp()
    rc()
    ok(amp("@e[tag=v,limit=1]", "slowness") == 3, f"{o} Net Slowness IV", amp("@e[tag=v,limit=1]", "slowness"))
    nap(5)
    near(b - hp(), 0 if o == "human" else 4, f"{o} Net hurt", .1)

for o in ("human", "uruk_hai"):
    heritage(o)
    here()
    ready()
    if o != "human":
        nap(10.5)  # the first draught's swifter blows wear off after 10 seconds
    heal()
    hold("orc_draught")
    face(0, -40)
    b = hp(P)
    attack_speed = attr("attack_speed")
    rc()
    near(b - hp(P), 4 if o == "human" else 0, f"{o} Orc-draught price")
    has(P, "speed", f"{o} draught speed")
    near(attr("attack_speed") / attack_speed, 1.2, f"{o} draught attack speed", .01)

heritage("human")
here()
hold("skin_changers_claw")
face(0, -40)
r(f"effect clear {P}")
rc()
near(attr("movement_speed"), .11, "Claw speed", .01)
v1("husk")
near(hit(10), 12, "Claw +20%")
nap(8.5)
near(attr("movement_speed"), .1, "Claw ends", .01)
hold("longbottom_pipe")
rc()
has(P, "regeneration", "Pipe regen")

here()
v1("spider")
hold("phial_of_galadriel")
face(0, -40)
r(f"effect give {P} darkness 60")
b = hp()
rc()
near(b - hp(), 4, "Phial burns spider", .1)
has("@e[tag=v,limit=1]", "glowing", "Phial reveals")
has(P, "darkness", "Phial lifts darkness", 0)

r("kill @e[type=!player]", "fill -2 -60 8 2 -54 8 stone")
here()
hold("hithlain")
face(0, -20)
rc()
nap(1)
z = r(f"data get entity {P} Pos[2]")
print(f"  Hithlain pulled to {z} (from 0.5; wall at 8)")
m = re.search(r"data: ([\d.]+)", z)
ok(m is not None and float(m.group(1)) > 3, "Hithlain pulls")
here()
r(f"item replace entity {P} weapon.offhand from entity {P} hotbar.0", f"item replace entity {P} hotbar.0 with minecraft:iron_sword")
face(0, -20)


def fed():
    """Hunger and saturation together, which a pull lowers by its cost."""
    food = num(r(f"data get entity {P} foodLevel"), r"data: ([\d.]+)") or 0
    return food + (num(r(f"data get entity {P} foodSaturationLevel"), r"data: ([\d.]+)") or 0)


f0 = fed()
rc()  # straight after the last pull: there is no cooldown
nap(1)
near(f0 - fed(), 1, "Hithlain costs 1 hunger point", .15)
m = re.search(r"data: ([\d.]+)", r(f"data get entity {P} Pos[2]"))
ok(m is not None and float(m.group(1)) > 3, "Hithlain pulls from the off-hand, a sword in the main")
r(f"item replace entity {P} weapon.offhand with air")
r("fill -2 -60 8 2 -54 8 air")
here()
hold("athelas")
face(0, -40)
rc()
has(P, "regeneration", "Athelas regen unwounded")

sect("pickaxe 3x3")
r("fill -3 -60 2 3 -55 4 stone", f"gamemode survival {P}")
r(f"tp {P} 0.5 -60 0.5 0 0")
hold("arkenstone_pickaxe_diamond")
nap(.5)
xdo("mousedown 1")
nap(1.6)
xdo("mouseup 1")
nap(.4)
n = sum(1 for x in range(-1, 2) for y in range(-60, -56)
        if re.search(r"(?i)passed", r(f"execute if block {x} {y} 2 air")))
print(f"  blocks gone in 1st layer: {n}")
ok(n >= 8, "Arkenstone pickaxe bores 3x3", n)
r("fill -3 -60 2 3 -55 4 air", "kill @e[type=item]")

r(f"clear {P}")
summary()
