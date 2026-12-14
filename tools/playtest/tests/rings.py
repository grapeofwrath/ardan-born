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
         "vilya": ["speed", "jump_boost"],
         "one": ["strength", "resistance", "regeneration", "invisibility", "night_vision"]}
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
    cost = 10 if ring_id == "one" else 40
    ok(s1 >= 100 or cost - 1 < s1 - s0 < cost + 5, f"{ring_id} +{cost} Shadow", f"{s0:.1f} -> {s1:.1f}")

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

sect("fading")
# One-minute stages, so the wound fades in three minutes; the config is put back after.
CONFIG = ROOT / "run-test/plugins/ArdanBorn/config.yml"
config = CONFIG.read_text()
CONFIG.write_text(config.replace("stage-minutes: 3", "stage-minutes: 1"))
r("ardanborn reload")


def respawn():
    for _ in range(8):
        h = hp(P)
        if h is not None and h > 0:
            break
        nap(2)
        xdo("mousemove 427 284 click 1")
        nap(1)


def fade():
    for _ in range(200):
        if pdc("morgul_stage") == 4:
            return True
        heal()
        nap(1)
    return False


try:
    r('summon wither_skeleton 0.5 -60 4.5 {Tags:["v"],NoAI:1b}')
    for i in range(1, 81):
        heal()
        r(f"damage {P} 4 minecraft:mob_attack by @e[tag=v,limit=1]")
        nap(.55)
        if pdc("morgul_stage") is not None:
            break
    r("kill @e[tag=v]")
    ok(pdc("morgul_stage") is not None, "wounded for the fading checks")
    ok(fade(), "the wound fades to stage 4")
    r(f"kill {P}")
    nap(1)
    respawn()
    ok(pdc("morgul_stage") == 3, "slain otherwise while fading: back to stage 3", pdc("morgul_stage"))
    ok(fade(), "the wound fades again")
    r(f"attribute {P} minecraft:max_health base set 4")
    for _ in range(30):
        if (hp(P) or 0) <= 0:
            break
        nap(1)
    ok((hp(P) or 0) <= 0, "the fading wound's Wither kills")
    nap(1)
    respawn()
    ok(pdc("morgul_stage") is None, "dying of the wound cures it", pdc("morgul_stage"))
finally:
    CONFIG.write_text(config)
    r("ardanborn reload", f"attribute {P} minecraft:max_health base set 400", f"effect clear {P}")
    heal()

sect("ring and Ore-sense")
# One right-click is sent for each hand. When Ore-sense takes the main hand's, the ring in the off-hand stays as it was.
heritage("dwarf")
wear("arkenstone", "head")
hold("minecraft:diamond_pickaxe")
xdo("key 1")
r(f"ardanborn give {P} ring_seven")
r(f"item replace entity {P} weapon.offhand from entity {P} hotbar.1", f"item replace entity {P} hotbar.1 with air")


def sense():
    """Sneak-right-clicks with the pickaxe over a diamond ore; returns the ore marked and the ring worn before and after."""
    r("kill @e[type=block_display]")
    here()
    face(0, 60)
    r("setblock 2 -62 0 diamond_ore")
    before = pdc("ring_worn") or 0
    sneak(True)
    nap(.4)
    rc()
    nap(.6)
    sneak(False)
    nap(.5)
    return cnt("@e[type=block_display]"), before, pdc("ring_worn") or 0


marked, before, after = sense()
ok(marked >= 1, "Ore-sense with a ring off in the off-hand", f"marks {marked}")
ok(before == after == 0, "the ring stays off", f"{before}->{after}")
hold(None)
face(0, -40)
rc()
ok(pdc("ring_worn") == 1, "the ring still goes on with an empty main hand")
hold("minecraft:diamond_pickaxe")
left = cooldowns().get("OreSenseEffect")
ok(left is not None and left > 30, "Ore-sense waits its cooldown", left)
ready()
marked, before, after = sense()
ok(marked >= 1, "Ore-sense with the ring on", f"marks {marked}")
ok(before == after == 1, "the ring stays on", f"{before}->{after}")
r("setblock 2 -62 0 dirt", "kill @e[type=block_display]", f"clear {P}")
summary()
