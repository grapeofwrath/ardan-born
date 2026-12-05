# Rings of Power, betrayal and the Morgul wound.
from playtest import *

setup()
sect("ring powers")
heritage("human")


def put_on(ring_id):
    """Puts a released ring in the off-hand and calls on it."""
    r(f"clear {P}")
    nap(2.5)
    r(f"ardanborn ring release {ring_id}")
    hold(f"ring_{ring_id}")
    r(f"item replace entity {P} weapon.offhand from entity {P} weapon.mainhand",
      f"item replace entity {P} weapon.mainhand with air")
    here()
    face(0, -40)
    rc()


wants = {"narya": ["fire_resistance", "strength"], "nenya": ["water_breathing", "dolphins_grace", "resistance"],
         "vilya": ["speed", "slow_falling"], "one": ["strength", "resistance"]}
for ring_id in ("narya", "nenya", "vilya", "one"):
    put_on(ring_id)
    nap(1.6)
    for effect in wants[ring_id]:
        has(P, effect, f"ring {ring_id} {effect}")
    if ring_id == "narya":
        v1("husk")
        hit(5)
        ok(re.search(r"data: [1-9]", r("data get entity @e[tag=v,limit=1] Fire")), "Narya sets alight")
    if ring_id == "vilya":
        r(f"damage {P} 100 minecraft:generic")
        x = hp(P)
        nap(10.2)
        near(hp(P) - x, 4, "Vilya heals 10s", .1)

sect("deathless")
heritage("human")
for ring_id in ("one", "nine"):
    put_on(ring_id)
    nap(3.5)
    heal()
    s0 = pdc("shadow") or 0
    v1("husk")
    r(f"damage {P} 5000 minecraft:mob_attack by @e[tag=v,limit=1]")
    h = hp(P)
    heal()
    near(h, 2, f"{ring_id} Deathless leaves 1 heart")
    nap(.1)
    s1 = pdc("shadow") or 0
    ok(s1 >= 100 or 39 < s1 - s0 < 45, f"{ring_id} +40 Shadow", f"{s0:.1f} -> {s1:.1f}")

t = 0
while t < 45:
    t += 1
    nap(2)
    heal()
    if cnt("@e[type=wither_skeleton]"):
        break
print(f"  betrayal after ~{t * 2}s")
ok(cnt("@e[type=wither_skeleton]") == 2, "Nine betrays: 2 servants")
ok("nugget" not in r(f"data get entity {P} equipment.offhand.id"), "ring left the hand")
ok(cnt("@e[type=item]") >= 1, "ring dropped in the world")

if (hp(P) or 0) <= 0:
    sys.exit("dead")
sect("morgul")
r(f"clear {P}", f"effect clear {P}")
got = 0
for i in range(1, 26):
    heal()
    r(f"damage {P} 4 minecraft:mob_attack by @e[type=wither_skeleton,limit=1]")
    nap(.55)
    if pdc("morgul_stage") is not None:
        got = i
        break
ok(got, "servant wounds (50%)", f"after {got} hit(s)")
nap(1.2)
has(P, "slowness", "stage 1 Slowness")
r("kill @e[type=!player]", f"effect clear {P}")
hold("miruvor")
face(0, -40)
eat()
ok(pdc("morgul_stage") is None, "Miruvor cures stage 1")

r('summon wither_skeleton 0.5 -60 4.5 {Tags:["v"],NoAI:1b}')
n = 0
for i in range(1, 61):
    heal()
    r(f"damage {P} 4 minecraft:mob_attack by @e[tag=v,limit=1]")
    nap(.55)
    n = i
    if pdc("morgul_stage") is not None:
        break
print(f"  wild wither skeleton wounded after {n} hits (10% each)")
r("kill @e[tag=v]")
r(f"clear {P}")
if pdc("morgul_stage") is not None:
    hold("athelas")
    face(0, -40)
    rc()
    ok(pdc("morgul_stage") is None, "Athelas cures")
r(f"clear {P}")
summary()
