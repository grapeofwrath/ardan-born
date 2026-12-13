# The Loremaster's enchantments, given by component, and the Staff of Gandalf.
from playtest import *

setup()
sect("enchants")


def ench(item, enchant, level):
    """A vanilla item with one of our enchantments, for hold() or a slot."""
    return f'minecraft:{item}[minecraft:enchantments={{"ardanborn:{enchant}":{level}}}]'


def mod(attribute, key):
    return num(r(f"attribute {P} minecraft:{attribute} modifier value get ardanborn:{key}"), r"is ([-\d.]+)")


heritage("human")
here()

# Registered: /enchant knows them, and they fit only their items.
hold("minecraft:diamond_sword")
ok("Applied" in r(f"enchant {P} ardanborn:thirst 3"), "enchant Thirst on a sword")
hold("minecraft:diamond_pickaxe")
ok("Applied" not in r(f"enchant {P} ardanborn:thirst 1"), "no Thirst on a pickaxe")

# Melee
hold(ench("diamond_sword", "giant_slayer", 5))
mob("husk")
near(hit(10), 12.5, "Giant-slayer V +25% vs a bigger foe")
mob("husk", hp=10, max=10)
near(hit(4), 4, "Giant-slayer nothing vs a smaller foe")
hold(ench("diamond_sword", "fell_blow", 3))
mob("husk")
got = []
for _ in range(4):
    got.append(hit(10))
    nap(0.6)  # past the mob's invulnerable ticks
near(got[0], 10, "Fell Blow first hit")
near(got[1], 11.2, "Fell Blow second hit +12%")
near(got[3], 13.6, "Fell Blow fourth hit +36%")
hold(ench("diamond_sword", "giant_slayer", 99))
mob("husk")
near(hit(10), 17.5, "Giant-slayer capped at +75%")
# Waylay: from behind (the husk faces away, as the tester does), more to a foe that isn't after you. Swords only.
hold(ench("diamond_sword", "waylay", 5))
mob("husk")
r("execute as @e[tag=v] at @s run tp @s ~ ~ ~ 0 0")
here()
near(hit(10), 17, "Waylay V +70% on an unaware foe from behind")
r("execute as @e[tag=v] at @s run tp @s ~ ~ ~ 180 0")
nap(.7)
near(hit(10), 10, "Waylay nothing from the front")
hold(ench("diamond_sword", "waylay", 99))
mob("husk")
r("execute as @e[tag=v] at @s run tp @s ~ ~ ~ 0 0")
near(hit(10), 20, "Waylay capped at +100%")
hold("minecraft:diamond_axe")
ok("Applied" not in r(f"enchant {P} ardanborn:waylay 1"), "no Waylay on an axe")

# Tools and armor held or worn
hold(ench("diamond_pickaxe", "deepdelver", 3))
nap(0.7)
near(mod("block_break_speed", "enchant_deepdelver"), 0.3, "Deepdelver III below Y 0")
hold("")
nap(0.7)
ok(mod("block_break_speed", "enchant_deepdelver") is None, "Deepdelver gone when put away")
r(f"item replace entity {P} armor.legs with " + ench("diamond_leggings", "bulwark", 4)[len("minecraft:"):])
r(f"item replace entity {P} armor.chest with " + ench("diamond_chestplate", "hardihood", 3)[len("minecraft:"):])
r(f"item replace entity {P} armor.head with " + ench("diamond_helmet", "hardihood", 2)[len("minecraft:"):])
nap(0.7)
near(mod("knockback_resistance", "enchant_bulwark"), 0.4, "Bulwark IV")
near(mod("max_health", "enchant_hardihood"), 5, "Hardihood III + II")
r(f"item replace entity {P} armor.head with " + ench("diamond_helmet", "iron_will", 3)[len("minecraft:"):])
r(f"effect give {P} minecraft:poison 10")
d = num(r(f'data get entity {P} active_effects[{{id:"minecraft:poison"}}].duration'), r"data: (\d+)", int)
near(d or 0, 140, "Iron Will III: poison 10s lasts 7s", 3)
r(f"effect clear {P}")
wear()
nap(0.7)
ok(mod("max_health", "enchant_hardihood") is None, "Hardihood gone when taken off")


def put(slot, item, enchant, level):
    """Wears an item with one of our enchantments: slot is head, chest, legs or feet."""
    r(f"item replace entity {P} armor.{slot} with " + ench(item, enchant, level)[len("minecraft:"):])
    nap(0.3)


def held(target):
    """Whether a creature is held in place by Tripping or Pinning."""
    return "-1" in r(f"attribute {target} minecraft:movement_speed modifier value get ardanborn:enchant_hold")


def orbs():
    """The experience lying in orbs, gathered up. Orbs drift to a player within 8 blocks: drop them farther off."""
    nap(1.5)
    total = 0
    for _ in range(60):
        v = num(r("data get entity @e[type=experience_orb,limit=1] Value"), r"data: (\d+)", int)
        if v is None:
            break
        total += v * (num(r("data get entity @e[type=experience_orb,limit=1] Count"), r"data: (\d+)", int) or 1)
        r("kill @e[type=experience_orb,limit=1]")
    return total


def xp_reset():
    r("kill @e[type=experience_orb]")


def gathered(item):
    """How many of an item the tester has, in the inventory and lying on the ground."""
    n = num(r(f"clear {P} minecraft:{item} 0"), r"Found (\d+)", int) or 0
    for _ in range(20):
        c = num(r(f'data get entity @e[type=item,limit=1,nbt={{Item:{{id:"minecraft:{item}"}}}}] Item.count'),
                r"data: (\d+)", int)
        if c is None:
            break
        n += c
        r(f'kill @e[type=item,limit=1,nbt={{Item:{{id:"minecraft:{item}"}}}}]')
    return n


def mine(block, tool, seconds=0.5):
    """Breaks one block in front of the tester with a tool, as a player does."""
    r(f"setblock 0 -59 1 {block}")
    hold(tool)
    face(0, 0)
    xdo("mousedown 1")
    nap(seconds)
    xdo("mouseup 1")
    nap(0.4)


def shoot(bow, pitch=-10, draw=1.2, again=True):
    """Looses an arrow from a bow; returns its speed just after. The client may miss the first draw after a bow is
    put in hand, so a shot that finds no arrow is tried once more."""
    r("kill @e[type=arrow]", f"clear {P} arrow", f"give {P} arrow 8")
    hold(bow)
    face(0, pitch)
    nap(0.4)
    xdo("mousedown 3")
    nap(draw)
    xdo("mouseup 3")
    nap(0.05)
    m = [float(x) for x in re.findall(r"(-?[\d.]+(?:E-?\d+)?)d", r("data get entity @e[type=arrow,limit=1] Motion"))]
    if len(m) != 3:
        return shoot(bow, pitch, draw, False) if again else 0
    return sum(x * x for x in m) ** 0.5


# Melee: Thirst, Tripping, Plunder
heal()
r(f"damage {P} 40 minecraft:generic")
hold(ench("diamond_sword", "thirst", 3))
mob("husk")
nap(0.6)
b = hp(P)
hit(10)
near(hp(P) - b, 1.2, "Thirst III heals 12% of the blow")
hold(ench("diamond_sword", "tripping", 99))
tripped = 0
for _ in range(30):
    mob("husk")
    hit(4)
    tripped += held("@e[tag=v,limit=1]")
ok(0.25 <= tripped / 30 <= 0.75, "Tripping capped at a 50% chance", f"{tripped} of 30")
mob("husk")
nap(1.2)
for _ in range(10):
    hit(4)
    if held("@e[tag=v,limit=1]"):
        break
nap(1.3)
ok(not held("@e[tag=v,limit=1]"), "Tripping lets go after 1s")
for plunder in (0, 3):
    hold(ench("diamond_sword", "plunder", plunder) if plunder else "minecraft:diamond_sword")
    # The husks just struck drop experience as mob() clears them away: gather that up first.
    mob("husk", hp=1, max=20, z="20.5")
    nap(1.5)
    xp_reset()
    r(f"damage @e[tag=v,limit=1] 50 minecraft:player_attack by {P}")
    near(orbs(), 9 if plunder else 5, f"Plunder {plunder}: a husk's experience")

# Arrows marked as loosed by a bow: Pinning and Splintering
def marked_arrow(key, level, target, amount=10):
    r("kill @e[tag=ar]",
      f'summon arrow 0.5 -58 -8 {{Tags:["ar"],NoGravity:1b,Owner:[I;{U}],BukkitValues:{{"ardanborn:{key}":{level}}}}}')
    r(f"damage {target} {amount} minecraft:arrow by @e[tag=ar,limit=1] from {P}")
    r("kill @e[tag=ar]")


hold("")
mob("husk")
marked_arrow("enchant_pinning", 2, "@e[tag=v,limit=1]")
ok(held("@e[tag=v,limit=1]"), "Pinning holds the creature struck")
nap(1.3)
ok(not held("@e[tag=v,limit=1]"), "Pinning II lets go after 1s")
mob("husk")
r("tag @e[tag=v] add m")
mob("husk", x="2.5", keep=True)
mob("husk", x="-1.5", keep=True)
mob("husk", x="0.5", z="9.5", keep=True)
marked_arrow("enchant_splintering", 2, "@e[tag=m,limit=1]", 9)
near(1000 - hp("@e[tag=v,tag=!m,x=2.5,y=-60,z=4.5,distance=..0.6,limit=1]"), 3, "Splintering: a near foe takes a third")
near(1000 - hp("@e[tag=v,tag=!m,x=-1.5,y=-60,z=4.5,distance=..0.6,limit=1]"), 3, "Splintering II: and a second")
near(1000 - hp("@e[tag=v,x=0.5,y=-60,z=9.5,distance=..0.6,limit=1]"), 0, "Splintering: none beyond 4 blocks")
r("kill @e[tag=v]")

# Bows, really drawn: Far-flight, Steady Hand, Ricochet
plain = shoot("minecraft:bow")
far = shoot(ench("bow", "far_flight", 3))
near(far / plain if plain else 0, 1.45, "Far-flight III: arrows 45% faster", .12)
plain = shoot("minecraft:bow", draw=0.35)
steady = shoot(ench("bow", "steady_hand", 3), draw=0.35)
ok(plain and 1.25 <= steady / plain <= 2.1, "Steady Hand III: a quick shot flies as if drawn further",
   f"{plain:.2f} -> {steady:.2f}")
r("kill @e[type=arrow]")
shoot("minecraft:bow", pitch=12)
nap(2)
pz = num(r("data get entity @e[type=arrow,limit=1] Pos[2]"), r"([-\d.]+)d") or 0
shoot(ench("bow", "ricochet", 3), pitch=12)
nap(2)
rz = num(r("data get entity @e[type=arrow,limit=1] Pos[2]"), r"([-\d.]+)d") or 0
ok(rz > pz + 2, "Ricochet: a glancing arrow bounces on", f"plain {pz:.1f}, ricochet {rz:.1f}")
r("kill @e[type=arrow]", f"clear {P} arrow")

# Tools, really used: Lore-gathering, Ready Hand, Collier, Gravel-ward
fast = "netherite_pickaxe"
for lore in (0, 99):
    r("kill @e[type=item]", "kill @e[type=experience_orb]", f"xp set {P} 0 levels", f"xp set {P} 0 points")
    for _ in range(4):
        tool = '[minecraft:enchantments={"minecraft:efficiency":5' + (f',"ardanborn:lore_gathering":{lore}' if lore else "") + "}]"
        mine("diamond_ore", f"minecraft:{fast}{tool}")
    nap(1.5)
    level = num(r(f"xp query {P} levels"), r"has (\d+)", int) or 0
    got = level * level + 6 * level + (num(r(f"xp query {P} points"), r"has (\d+)", int) or 0)
    if lore:
        ok(got >= 36, "Lore-gathering capped: ores give three times the experience", got)
    else:
        ok(got <= 28, "diamond ore without Lore-gathering", got)
r("kill @e[type=item]", f"clear {P}")
mine("stone", f'minecraft:{fast}[minecraft:enchantments={{"minecraft:efficiency":5,"ardanborn:ready_hand":1}}]')
ok(cnt("@e[type=item]") == 0 and holds("minecraft:cobblestone"), "Ready Hand: the cobblestone goes into the inventory")
r("kill @e[type=item]", f"clear {P}")
mine("oak_log", 'minecraft:netherite_axe[minecraft:enchantments={"minecraft:efficiency":5,"ardanborn:collier":10}]')
nap(0.8)
near(gathered("charcoal"), 1, "Collier capped: every log gives charcoal")
r("kill @e[type=item]", "fill 0 -58 1 0 -56 1 gravel")
mine("stone", f'minecraft:{fast}[minecraft:enchantments={{"minecraft:efficiency":5,"ardanborn:gravel_ward":1}}]')
nap(0.3)
ok(cnt("@e[type=falling_block]") == 0 and "passed" in r("execute if block 0 -58 1 air").lower(),
   "Gravel-ward: the gravel above breaks at once")
nap(0.8)
near(gathered("gravel") + gathered("flint"), 3, "Gravel-ward: all three drop")
r("kill @e[type=item]", "fill -1 -60 1 1 -55 1 air", f"clear {P}")

# Armor: Reflex, Riposte, Lifebond, Unnoticed
heal()
put("chest", "diamond_chestplate", "reflex", 99)
caught = 0
for _ in range(30):
    r("kill @e[tag=ar]", 'summon arrow 0.5 -58 -8 {Tags:["ar"],NoGravity:1b}')
    b = hp(P)
    r(f"damage {P} 4 minecraft:arrow by @e[tag=ar,limit=1]")
    caught += hp(P) == b
    nap(0.55)
r("kill @e[tag=ar]")
ok(0.25 <= caught / 30 <= 0.75, "Reflex capped at a 50% chance", f"{caught} of 30")
n = num(r(f"clear {P} minecraft:arrow 0"), r"(\d+)", int) or 0
near(n, caught, "Reflex: each caught arrow is in the inventory")
r(f"clear {P}")
put("chest", "diamond_chestplate", "riposte", 3)
mob("husk")
r(f"damage {P} 2 minecraft:mob_attack by @e[tag=v,limit=1]")
near(hit(10), 13, "Riposte III: the answering blow +30%")
nap(0.6)
near(hit(10), 10, "Riposte: only the one blow")
put("chest", "diamond_chestplate", "lifebond", 3)
r(f"damage {P} 50 minecraft:generic")
nap(0.6)
b = hp(P)
r(f"effect give {P} minecraft:instant_health 1 0")
nap(0.3)
near(hp(P) - b, 4.96, "Lifebond III: healing 24% greater")
r(f"clear {P}")
for unnoticed in (0, 3):
    # A skeleton that can't walk: it shoots only if it has noticed you. Its follow range is 16; Unnoticed III makes it 11.2.
    if unnoticed:
        put("head", "diamond_helmet", "unnoticed", unnoticed)
    r("kill @e[tag=v]")  # the husk from Riposte would stand in the line of fire
    here()
    heal()
    nap(0.6)
    b = hp(P)
    r("kill @e[tag=u]", "kill @e[type=arrow]",
      'summon skeleton 0.5 -60 14.5 {Tags:["u"],PersistenceRequired:1b,attributes:[{id:"minecraft:movement_speed",base:0}],'
      'equipment:{mainhand:{id:"minecraft:bow",count:1},head:{id:"minecraft:leather_helmet",count:1}}}')
    nap(6)
    lost = b - hp(P)  # an arrow that strikes is gone at once, so what it took tells
    if unnoticed:
        ok(lost == 0, "Unnoticed III: a skeleton 14 blocks off does not notice you", f"lost {lost}")
    else:
        ok(lost > 0, "a skeleton 14 blocks off shoots at you", f"lost {lost}")
r("kill @e[tag=u]", "kill @e[type=arrow]", f"clear {P}")

# Leggings and boots, really moved: Enduring Stride, Bounding, Swiftclimb, Stomp, Cinderwalk
def exh():
    return num(r(f"data get entity {P} foodExhaustionLevel"), r"data: ([\d.]+)") or 0


def sprint(seconds):
    here()
    r(f"effect give {P} minecraft:saturation 1 10")
    nap(0.3)
    e0 = exh()
    xdo("keydown ctrl keydown w")
    nap(seconds)
    jumped = ev(P, "jump_boost")
    xdo("keyup w keyup ctrl")
    return (exh() - e0) % 4, jumped


normal, _ = sprint(1.5)
put("legs", "diamond_leggings", "enduring_stride", 3)
stride, _ = sprint(1.5)
ok(normal > 0.05 and stride / normal < 0.75, "Enduring Stride III: sprinting less hungry", f"{normal:.3f} -> {stride:.3f}")
put("legs", "diamond_leggings", "bounding", 2)
_, jumped = sprint(1.2)
ok(jumped, "Bounding: Jump Boost while sprinting")
here()
nap(1)
has(P, "jump_boost", "Bounding: none when not sprinting", 0)
r(f"clear {P}")


def climb():
    r("fill -1 -60 2 1 -45 2 stone", "fill 0 -60 1 0 -45 1 ladder[facing=north]")
    here()
    face(0, -30)
    xdo("keydown w")
    nap(1.5)
    xdo("keyup w")
    y = num(r(f"data get entity {P} Pos[1]"), r"([-\d.]+)d") or -60
    r("fill -1 -60 1 1 -45 2 air")
    here()
    return y + 60


slow = climb()
put("feet", "diamond_boots", "swiftclimb", 3)
quick = climb()
ok(slow > 1 and quick / slow > 1.3, "Swiftclimb III: up ladders faster", f"{slow:.1f} -> {quick:.1f} blocks")
put("feet", "diamond_boots", "stomp", 3)
mob("husk", z="1.5")
r(f"tp {P} 0.5 -50 0.5")
nap(2)
near(1000 - hp(), 4.2, "Stomp III: a fall of 10 deals 60% of its 7 to a foe beside you", .3)
r("kill @e[tag=v]", f"clear {P}")

put("feet", "diamond_boots", "cinderwalk", 2)
r("fill -6 -61 -6 6 -61 6 lava", "setblock 0 -61 0 stone")
here()
xdo("keydown w")
nap(0.35)
xdo("keyup w")
nap(0.3)
crust = sum(1 for x in range(-6, 7) for z in range(-6, 7)
            if "passed" in r(f"execute if block {x} -61 {z} crying_obsidian").lower())
ok(crust >= 20, "Cinderwalk II: still lava beneath turns to crust", crust)
r(f"tp {P} 0.5 -60 30.5")
nap(13)
left = sum(1 for x in range(-6, 7) for z in range(-6, 7)
           if "passed" in r(f"execute if block {x} -61 {z} crying_obsidian").lower())
ok(left == 0, "Cinderwalk: the crust cracks back to lava when left", left)
r("fill -6 -61 -6 6 -61 6 grass_block", "setblock 0 -61 0 magma_block")
here()
heal()
nap(0.6)
b = hp(P)
nap(2)
near(hp(P) - b, 0, "Cinderwalk: magma does not burn")
r("setblock 0 -61 0 grass_block", f"clear {P}")

# Tridents, really thrown: Harpoon, Skewer, Deep-drag, Tidegate; and Pearl-diver
hold("minecraft:trident")
ok("Applied" in r(f"enchant {P} ardanborn:harpoon 1"), "enchant Harpoon on a trident")
ok("Applied" not in r(f"enchant {P} ardanborn:thirst 1"), "no Thirst on a trident")
hold("minecraft:diamond_sword")
ok("Applied" not in r(f"enchant {P} ardanborn:harpoon 1"), "no Harpoon on a sword")


def still(z, tag="t"):
    """A husk that thinks but cannot walk, so it can be thrown about (a husk without AI can't)."""
    r(f'summon husk 0.5 -60 {z} {{Tags:["{tag}"],Silent:1b,PersistenceRequired:1b,Health:1000f,attributes:['
      '{id:"minecraft:max_health",base:1000},{id:"minecraft:movement_speed",base:0},{id:"minecraft:armor",base:0},'
      '{id:"minecraft:knockback_resistance",base:0}]}')


def throw(trident, pitch=-2, crouch=False, again=True):
    """Throws a trident. The client may miss the first draw after one is put in hand: then it is thrown again."""
    r("kill @e[type=trident]")
    hold(trident)
    face(0, pitch)
    nap(0.4)
    if crouch:
        sneak(1)
    xdo("mousedown 3")
    nap(1.1)
    xdo("mouseup 3")
    nap(1.2)
    if crouch:
        sneak(0)
    if again and cnt("@e[type=trident]") == 0 and holds("minecraft:trident"):
        throw(trident, pitch, crouch, False)


def zpos(target):
    return num(r(f"data get entity {target} Pos[2]"), r"([-\d.]+)d") or 0


r("kill @e[type=!player]")
here()
still("8.5")
throw(ench("trident", "harpoon", 2))
ok(zpos("@e[tag=t,limit=1]") < 6.5, "Harpoon II: the husk struck is dragged toward you", f"z {zpos('@e[tag=t,limit=1]'):.1f}")
r("kill @e[tag=t]")
still("5.5", "t1")
still("9.5", "t2")
throw(ench("trident", "skewer", 1))
a, b = 1000 - (hp("@e[tag=t1,limit=1]") or 1000), 1000 - (hp("@e[tag=t2,limit=1]") or 1000)
ok(a > 0 and b > 0, "Skewer I: the trident passes through the first and strikes the second", f"{a:.1f}, {b:.1f}")
r("kill @e[tag=t1]", "kill @e[tag=t2]")
still("6.5")
throw(ench("trident", "deep_drag", 2))
has("@e[tag=t,limit=1]", "slowness", "Deep-drag: the creature struck is slowed")
r("kill @e[tag=t]", "kill @e[type=trident]")
here()
throw(ench("trident", "tidegate", 3), pitch=12, crouch=True, again=False)  # it is picked up where you land
z1 = zpos(P)
ok(z1 > 3, "Tidegate: a sneaking throw carries you to where it strikes", f"z {z1:.1f}")
here()
throw(ench("trident", "tidegate", 3), pitch=12, crouch=True, again=False)  # it is picked up where you land
ok(zpos(P) < 1.5, "Tidegate rests between throws", f"z {zpos(P):.1f}")
r("kill @e[type=trident]")
hold(ench("trident", "pearl_diver", 99))
r("kill @e[type=item]")
for _ in range(30):
    mob("squid", hp=1, max=1)
    r(f"damage @e[tag=v,limit=1] 50 minecraft:player_attack by {P}")
nap(1)
pearls = gathered("prismarine_shard") + gathered("prismarine_crystals")
ok(5 <= pearls <= 25, "Pearl-diver capped: half the squid slain give prismarine", f"{pearls} of 30")
r("kill @e[type=item]", f"clear {P}")

# Staff of Gandalf
here()
mob("husk")
r("tp @e[tag=v] 3.5 -60 0.5")
hold("staff_of_gandalf")
face(0, -60)
vh = hp()
rc()
near(vh - hp(), 12, "Staff of Gandalf undead", .1)
has("@e[tag=v,limit=1]", "glowing", "Staff glow")
vh = hp()
rc()
ok(vh - hp() < 6, "Staff rests 30s", vh - hp())
hold("")
set_class("cleric")
summary()
