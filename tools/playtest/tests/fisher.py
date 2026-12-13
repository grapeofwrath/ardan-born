# The 1.2 additions: Teleri underwater, Great Eagle lift and Sky-lance, the Fisherman, Healing Herbs, Note in a
# Bottle and the Rune of Anor. About 10 minutes; the fishing at the end casts for real. ONLY_FISH=1 skips to it.
import os

from playtest import *

setup()
r("gamerule keep_inventory true", f"effect clear {P}")


# ------------------------------------------------------------------ helpers
def held(item):
    return num(r(f'clear {P} *[custom_data~{{PublicBukkitValues:{{"ardanborn:item":"{item}"}}}}] 0'), r"Found (\d+)", int) or 0


def count(item):
    return num(r(f"clear {P} minecraft:{item} 0"), r"Found (\d+)", int) or 0


def ypos():
    return num(r(f"data get entity {P} Pos[1]"), r"data: (-?[\d.]+)")


def exh():
    return num(r(f"data get entity {P} foodExhaustionLevel"), r"data: (-?[\d.]+)") or 0


def speed():
    m = [float(x) for x in re.findall(r"(-?[\d.]+(?:E-?\d+)?)d", r(f"data get entity {P} Motion"))]
    return math.sqrt(sum(v * v for v in m[:3]))


def dj():
    """A double jump."""
    xdo("keydown space sleep 0.1 keyup space sleep 0.15 keydown space sleep 0.1 keyup space")
    nap(.2)


def craft(*slots):
    """Crafts in a crafter: rows of three, each slot an item SNBT body or ' '. Returns the ardanborn id made, or ''."""
    items = [f"{{Slot:{i}b,{s},count:1}}" for i, s in enumerate(slots) if s != " "]
    r("kill @e[type=item]", "setblock 10 -60 10 air",
      f"setblock 10 -60 10 crafter[orientation=up_north]{{Items:[{','.join(items)}]}}", "setblock 11 -60 10 redstone_block")
    # A busy server (after lore's thousands of loot chests) can craft late: wait up to 3s for the result, and let
    # any late item land before clearing up, so it is not taken for the next craft's.
    q = '@e[type=item,x=10.5,y=-60,z=10.5,distance=..6,limit=1,nbt={Item:{components:{"minecraft:custom_data":{}}}}]'
    m = None
    for _ in range(15):
        nap(.2)
        made = r(f'data get entity {q} Item.components."minecraft:custom_data".PublicBukkitValues."ardanborn:item"')
        m = re.search(r'"(\w+)"', made)
        if m:
            break
    r("setblock 11 -60 10 air", "setblock 10 -60 10 air")
    nap(.5)
    r("kill @e[type=item]")
    return m.group(1) if m else ""


def hungry():
    """Hunger until the tester can eat. Hunger burns saturation first, and an earlier script can leave plenty."""
    r(f"effect give {P} hunger 10 250")
    for _ in range(20):
        nap(0.5)
        if (food() or 20) <= 16:
            break
    r(f"effect clear {P}")


def item_id(name):
    return f'id:"minecraft:{name}"'


# ------------------------------------------------------------------ give and craft
sect("items")
for item in ("healing_herbs", "note_in_a_bottle", "fish_and_chips", "smoked_salmon", "rune_stone_anor"):
    r(f"clear {P}")
    o = r(f"ardanborn give {P} {item}")
    ok(o.startswith("Gave 1"), f"give {item}", o)
r(f"clear {P}")
ok(craft(" ", item_id("poppy"), " ", item_id("dandelion"), item_id("fern"), item_id("cornflower"), " ", item_id("bone_meal"),
         " ") == "healing_herbs", "craft Healing Herbs (mixed flowers)")
ok(craft(item_id("charcoal"), item_id("blaze_powder"), item_id("charcoal"), item_id("blaze_powder"), item_id("amethyst_shard"),
         item_id("blaze_powder"), item_id("charcoal"), item_id("blaze_powder"), item_id("charcoal")) == "rune_stone_anor",
   "craft Anor rune-stone")
ok(craft(item_id("cooked_cod"), item_id("cooked_cod"), item_id("baked_potato"), item_id("baked_potato")) == "",
   "crafter never makes Fish and Chips")
ok(craft(item_id("cooked_salmon"), item_id("cooked_salmon"), item_id("cooked_salmon"), item_id("charcoal")) == "",
   "crafter never makes Smoked Salmon")

if not os.environ.get("ONLY_FISH"):
    # ------------------------------------------------------------------ Teleri
    sect("teleri")
    heritage("teleri")
    here()
    r("fill -1 -63 -1 1 -61 1 water", f"tp {P} 0.5 -63 0.5")
    nap(1.5)
    has(P, "night_vision", "Teleri night vision underwater")
    near(attr("gravity"), 0, "Teleri weightless underwater")
    y0 = ypos()
    nap(2)
    ok(abs(ypos() - y0) < .1, "Teleri hangs still", ypos() - y0)
    # Afloat, vanilla mines a fifth as fast again: Shipwright's Hands makes up for it.
    r("fill -1 -63 -1 1 -59 1 water", f"tp {P} 0.5 -62 0.5")
    nap(1.5)
    near(attr("submerged_mining_speed"), 1, "Shipwright's Hands underwater")
    near(attr("block_break_speed"), 5, "Shipwright's Hands afloat")
    sneak(True)
    nap(3)
    near(attr("block_break_speed"), 1, "Shipwright's Hands on the sea floor: no more")
    sneak(False)
    # Step ashore beside the pool and fill it before coming back: standing over the water, the tester could sink
    # in and see again.
    r(f"tp {P} 4.5 -60 4.5")
    r("fill -1 -60 -1 1 -59 1 air", "fill -1 -63 -1 1 -62 1 dirt", "fill -1 -61 -1 1 -61 1 grass_block")
    here()
    nap(1.5)
    has(P, "night_vision", "Teleri night vision ends ashore", 0)
    near(attr("gravity"), .08, "Teleri gravity back ashore")
    near(attr("block_break_speed"), 1, "Shipwright's Hands ashore: no more")
    r(f"effect give {P} night_vision 60")
    nap(1.5)
    has(P, "night_vision", "a potion's night vision stays ashore")
    r(f"effect clear {P}")
    heritage("human")
    here()

    # ------------------------------------------------------------------ Great Eagle
    sect("great eagle")
    heritage("great_eagle")
    here()
    face(0, 0)
    dj()
    nap(.8)
    ok(ypos() < -50, "level double jump only glides", ypos())
    r(f"tp {P} 0.5 -60 0.5")
    nap(1.5)
    face(0, -80)
    dj()
    nap(.9)
    ok(ypos() > -48, "look up and double jump: lifted", ypos())
    r(f"tp {P} 0.5 -60 0.5")
    nap(1.5)
    face(0, -80)
    dj()
    nap(.9)
    ok(ypos() < -50, "lift on cooldown", ypos())
    for spear, aeglos in (("minecraft:iron_spear", False), ("aeglos_diamond", True)):
        name = "Aeglos" if aeglos else "spear"
        hold(spear)
        r(f"tp {P} 0.5 40 0.5 0 10")
        nap(.3)
        dj()
        nap(.6)
        e = exh()
        s = speed()
        xdo("key f")
        nap(.1)
        t = speed()
        ok(t > s + (.6 if aeglos else .3), f"{name} Sky-lance push", f"{s:.2f} -> {t:.2f}")
        spent = exh() - e + 4  # exhaustion wraps at 4, taking a hunger point
        near(spent - 4 * int(spent / 4), 2, f"{name} Sky-lance costs 2 exhaustion", .1)
        r(f"tp {P} 0.5 -60 0.5")
        nap(1.5)
        r(f"tp {P} 0.5 40 0.5 0 10")
        nap(.3)
        dj()
        nap(.6)
        e = exh()
        s = speed()
        xdo("click 3")
        nap(.1)
        ok(speed() < s + .2, f"{name} right-click charge: no push", f"{s:.2f} -> {speed():.2f}")
        near(exh() - e, 0, f"{name} right-click costs no hunger", .1)
        r(f"tp {P} 0.5 -60 0.5")
        nap(1.5)
    hold("")
    face(0, 0)
    heritage("human")
    here()

    # ------------------------------------------------------------------ Fisherman
    sect("fisherman")
    set_class("fisherman")
    here()
    hungry()
    hold("minecraft:tropical_fish")
    face(0, -30)
    eat()
    has(P, "dolphins_grace", "Fisherman bright-fish meal: Dolphin's Grace")
    has(P, "water_breathing", "bright-fish meal: Water Breathing")
    set_class("warrior")
    r(f"effect clear {P}")
    hungry()
    hold("minecraft:tropical_fish")
    eat()
    has(P, "dolphins_grace", "no meal for others", 0)
    set_class("fisherman")
    # A note opened here: a map, or the note kept with a message.
    r(f"clear {P}")
    hold("note_in_a_bottle")
    face(0, -30)
    t0 = now()
    rc()
    nap(2)
    took = now() - t0
    maps = count("filled_map")
    ok(maps == 1 and held("note_in_a_bottle") == 0 or maps == 0 and held("note_in_a_bottle") == 1,
       "Note in a Bottle: a map, or kept", f"maps {maps}, took {took:.1f}s")
    r(f"clear {P}")
    r(f"execute in minecraft:the_nether run tp {P} 0.5 100 0.5")
    nap(1)
    hold("note_in_a_bottle")
    rc()
    ok(held("note_in_a_bottle") == 1 and count("filled_map") == 0, "no map in the Nether")
    here()

set_class("fisherman")
here()


# Real fishing, from an open pool: Anor cooks, bait is spent.
def pool():
    r("fill -8 -63 4 8 -61 20 water", "fill -8 -60 4 8 -55 20 air")


def cast_all(n):
    for _ in range(n):
        r(f"tp {P} 0.5 -60 2.5 0 50")
        nap(.3)
        xdo("click 3")
        nap(1)
        # Reel when the bobber is pulled under (it rests about y -60.1; a bite drags it below -60.4).
        for _ in range(400):
            y = num(r("data get entity @e[type=fishing_bobber,limit=1] Pos[1]"), r"data: (-?[\d.]+)d")
            if y is not None and y < -60.35:
                break
            nap(.05)
        xdo("click 3")
        nap(1.2)
    r(f"tp @e[type=item,distance=..30] {P}")
    nap(1.5)
    return {fish: count(fish) for fish in ("cod", "salmon", "cooked_cod", "cooked_salmon", "tropical_fish", "pufferfish")}


pool()
r(f"clear {P}")
r(f'item replace entity {P} hotbar.0 with fishing_rod[enchantments={{lure:3}},custom_data={{PublicBukkitValues:{{"ardanborn:runes":["anor"]}}}}]',
  f"item replace entity {P} weapon.offhand with tropical_fish 64")
xdo("key 1")
c = cast_all(10)
left = num(r(f"data get entity {P} equipment.offhand.count"), r"data: (\d+)", int)
bait = 64 - (left or 0)
ok(c["cod"] + c["salmon"] == 0, "Anor: no raw cod or salmon",
   f"raw {c['cod']}+{c['salmon']}, cooked {c['cooked_cod']}+{c['cooked_salmon']}")
ok(c["cooked_cod"] + c["cooked_salmon"] > 0, "Anor: cooked fish caught")
print(f"  bait used: {bait}")
r("fill -8 -63 4 8 -62 20 dirt", "fill -8 -61 4 8 -61 20 grass_block", f"clear {P}")
set_class("herbalist")
heritage("human")
summary()
