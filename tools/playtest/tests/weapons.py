# Weapon bonuses, barding, marked arrows and Cleave.
from playtest import *

setup()
sect("weapons")


def wp(o, item, kind, want, name, glow=False, **mob_options):
    heritage(o)
    wear()
    here()
    hold(item)
    mob(kind, **mob_options)
    if glow:
        r("effect give @e[tag=v] minecraft:glowing 30")
    near(hit(10), 10 * want, f"{o} {item} vs {kind} {name}")


wp("human", "sting_diamond", "spider", 1.25, "")
wp("hobbit", "sting_diamond", "spider", 1.5625, "unwary")
wp("hobbit", "sting_diamond", "husk", 1.25, "unwary")
wp("human", "sting_diamond", "husk", 1, "")
wp("human", "sting_diamond", "cave_spider", 1.25, "")
for t in ("pillager", "vindicator", "evoker", "piglin_brute", "zombified_piglin"):
    wp("human", "orcrist_diamond", t, 1.2, "")
wp("noldor", "orcrist_diamond", "pillager", 1.2, "")
has("@e[tag=v,limit=1]", "weakness", "noldor Orcrist weakness")
wp("noldor", "orcrist_diamond", "piglin_brute", 1.5, "+Wrath")
wp("human", "orcrist_diamond", "husk", 1, "")
wp("human", "anduril_diamond", "husk", 1, "")
f = r("data get entity @e[tag=v,limit=1] Fire")
ok(re.search(r"data: ([1-9]\d*)s", f), "Anduril burns undead", f)
wp("dunedain", "anduril_diamond", "husk", 1.05, "")
wp("human", "anduril_diamond", "pillager", 1, "")
wp("human", "axe_of_azaghal_diamond", "husk", 1.15, "big")
wp("dwarf", "axe_of_azaghal_diamond", "husk", 1.5, "big+Durin")
has("@e[tag=v,limit=1]", "slowness", "Axe of Durin slow")
wp("human", "axe_of_azaghal_diamond", "husk", 1, "small", max=30, hp=30)
wp("human", "scimitar_of_isengard_diamond", "husk", 1.25, "wounded", hp=400)
wp("human", "scimitar_of_isengard_diamond", "husk", 1, "healthy")
wp("human", "aeglos_diamond", "husk", 1.25, "glowing", glow=True)
wp("human", "aeglos_diamond", "husk", 1, "plain")
wp("human", "spear_of_the_havens", "husk", 1, "")
wp("teleri", "spear_of_the_havens", "husk", 1.15, "")
for o in ("human", "rohirrim"):
    heritage(o)
    wear()
    here()
    hold("spear_of_the_mark_diamond")
    mob("pillager")
    near(hit(10), 10 if o == "human" else 10 * 1.15 * 1.2, f"{o} Spear of Mark on foot vs illager")
    horse()
    mob("husk")
    near(hit(10), 11.5 if o == "human" else 16, f"{o} Spear of Mark mounted (cap .60)")
    unhorse()
wp("rohirrim", "minecraft:iron_spear", "husk", 1.15, "Spear-hardy")
for o in ("human", "peredhil"):
    heritage(o)
    hold("hadhafang_diamond")
    horse()
    mob("husk")
    near(hit(10), 10 if o == "human" else 11.5, f"{o} Hadhafang mounted")
    unhorse()
    hold("hadhafang_diamond")
    nap(.8)
    r(f"damage {P} 100 minecraft:generic")
    mob("husk", hp=1)
    b = hp(P)
    r(f"damage @e[tag=v,limit=1] 50 minecraft:player_attack by {P}")
    near(hp(P) - b, 2, f"{o} Hadhafang kill heal", .4)


def ar(o, key, want, name, kind="husk", **mob_options):
    heritage(o)
    here()
    mob(kind, **mob_options)
    near(arrow(10, "arrow", key), 10 * want, f"{o} {key} arrow {name}")


ar("human", "galadhrim_arrow", 1.2, "unhurt")
ar("silvan", "galadhrim_arrow", 1.2, "unhurt")
has("@e[tag=v,limit=1]", "slowness", "silvan Galadhrim slow")
ar("human", "galadhrim_arrow", 1, "hurt", hp=900)
r("time set midnight")
ar("human", "hunting_arrow", 1, "night")
ar("beorning", "hunting_arrow", 1.2, "night")
r("time set noon")
ar("beorning", "hunting_arrow", 1, "day")
ar("silvan", "x", 1.5, "spider Bane", kind="spider")
for o in ("human", "rohirrim"):
    heritage(o)
    here()
    r("kill @e[tag=h]",
      'summon horse 0.5 -60 0.5 {Tags:["h"],Tame:1b,NoAI:1b,Health:40f,attributes:[{id:"minecraft:max_health",base:100},'
      '{id:"minecraft:armor",base:0}],equipment:{saddle:{id:"saddle",count:1}}}')
    hold("barding_of_the_mark_diamond")
    r(f"item replace entity @e[tag=h,limit=1] armor.body from entity {P} weapon.mainhand",
      f"ride {P} mount @e[tag=h,limit=1]")
    nap(.4)
    b = hp("@e[tag=h,limit=1]")
    r("damage @e[tag=h,limit=1] 10 minecraft:generic")
    e = hp("@e[tag=h,limit=1]")
    near(b - e, 8, f"{o} Barding")
    nap(10.1)
    g = hp("@e[tag=h,limit=1]") - e
    ok(g <= 2 if o == "human" else 4 <= g <= 6, f"{o} Barding heal 10s", g)
    unhorse()

sect("cleave")
set_class("warrior")
for o, item in (("human", "minecraft:diamond_axe"), ("dwarf", "minecraft:diamond_axe"),
                ("noldor", "minecraft:diamond_sword"), ("human", "anduril_diamond"), ("dwarf", "axe_of_azaghal_diamond")):
    heritage(o)
    wear()
    here()
    hold(item)
    v1("husk", z="2.7")
    r('summon husk 2.3 -60 3.0 {Tags:["w"],NoAI:1b,Silent:1b,Health:1000f,attributes:[{id:"minecraft:max_health",base:1000},'
      '{id:"minecraft:armor",base:0}]}')
    nap(3.5)
    face(0, 10)
    b = hp()
    xdo("click 1")
    nap(.6)
    d = b - hp()
    s = 1000 - hp("@e[tag=w,limit=1]")
    near(s / d if d else 0, .5, f"{o} {item} Cleave splash is half (main {d:.2f})", .02)
set_class("herbalist")
summary()
