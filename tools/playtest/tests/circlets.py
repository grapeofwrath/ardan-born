# The 1.5 additions: the Fisherman's bait and warm seas, the ring changes, buffs that stack, and the new
# adornments (circlets and tokens among them). About 15 minutes; the fishing at the end casts for real.
import os

from playtest import *

setup()
heritage("human")
r(f"attribute {P} minecraft:max_health base set 20", f"effect clear {P}")
X = {"circlet": 0, "necklace": 2, "back": 4, "belt": 6, "token": 8}


def worn(slot_name):
    return bool(re.search(r"(?i)passed", r(f'execute if data entity {P} BukkitValues."ardanborn:adornment_{slot_name}"')))


def shift_cl(column, y=159):
    xdo(f"mousemove {281 + 36 * column} {y}")
    nap(.35)
    xdo("keydown shift")
    nap(.2)
    xdo("click 1")
    nap(.2)
    xdo("keyup shift")
    nap(.5)


def bare():
    """Takes every adornment off, through the screen."""
    r(f"execute as {P} run adornments")
    nap(1.2)
    for column in X.values():
        shift_cl(column)
    xdo("key Escape")
    nap(.8)
    r(f"clear {P}")
    ok(not any(worn(s) for s in X), "stripped")


def wearit(item):
    """Puts one adornment on by right-click, with nothing else worn."""
    bare()
    r(f"ardanborn give {P} {item}")
    nap(.3)
    xdo("key 1")
    face(0, -40)
    rc()
    nap(.5)
    ok(any(worn(s) for s in X), f"wears {item}")


def full():
    r(f"attribute {P} minecraft:max_health base set 400", f"effect give {P} minecraft:instant_health 1 10")
    nap(.2)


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
    nap(1.6)


def ring_off():
    face(0, -40)
    rc()
    nap(1.2)
    r(f"clear {P}")


# ------------------------------------------------------------------ the screen
if section("screen order"):
    bare()
    for item, slot_name in (("circlet_of_idril", "circlet"), ("white_gem_of_arwen", "necklace"),
                            ("key_of_bag_end", "token")):
        r(f"ardanborn give {P} {item}")
        nap(.3)
        xdo("key 1")
        face(0, -40)
        rc()
        nap(.5)
        ok(worn(slot_name), f"{item} goes to the {slot_name}")
    r(f"execute as {P} run adornments")
    nap(1.2)
    shot = TOOLS / "shot"
    subprocess.run([str(shot), os.environ.get("SHOT", "/tmp/adornments-screen.png")], stdout=subprocess.DEVNULL)
    xdo("key Escape")
    nap(.8)
    bare()

# ------------------------------------------------------------------ rings
if section("rings"):
    heritage("human")
    full()
    put_on("vilya")
    has(P, "jump_boost", "Vilya: Jump Boost")
    has(P, "slow_falling", "Vilya: no Slow Falling", want=False)
    ring_off()

    put_on("one")
    for effect in ("strength", "resistance", "regeneration", "invisibility", "night_vision"):
        has(P, effect, f"One Ring: {effect}")
    ok(amp(P, "strength") == 1, "One Ring: Strength II")
    # Dominion: two zombies near the bearer; one is turned on the other within 10 seconds.
    r("kill @e[type=!player]",
      'summon zombie 4 -60 6 {Tags:["dz"],PersistenceRequired:1b,Health:20f}',
      'summon zombie 6 -60 6 {Tags:["dz"],PersistenceRequired:1b,Health:20f}')
    r(f"effect give @e[tag=dz] minecraft:slowness 30 5 true")
    start = sum(hp(f"@e[tag=dz,limit=1,sort={s}]") or 0 for s in ("nearest", "furthest"))
    nap(16)
    after = sum(hp(f"@e[tag=dz,limit=1,sort={s}]") or 0 for s in ("nearest", "furthest"))
    ok(after < start or cnt("@e[tag=dz]") < 2, "One Ring: a zombie is turned on the other", f"{start} -> {after}")
    r("kill @e[tag=dz]")
    ring_off()
    nap(1.2)
    has(P, "night_vision", "One Ring off: Night Vision taken back", want=False)
    has(P, "invisibility", "One Ring off: Invisibility taken back", want=False)

    put_on("narya")
    heal()
    before = hp(P)
    r(f"damage {P} 4 minecraft:freeze")
    ok(hp(P) == before, "Narya: frost does no harm", f"{before} -> {hp(P)}")
    r("kill @e[type=!player]", 'summon magma_cube 0.5 -60 2.5 {Size:1,Tags:["mc"],PersistenceRequired:1b}')
    heal()
    before = hp(P)
    nap(5)
    ok(hp(P) == before, "Narya: a magma cube lets the bearer be", f"{before} -> {hp(P)}")
    r("kill @e[tag=mc]")

if section("buffs that stack"):
    # Narya gives Strength I; the Horn of Gondor's Strength I on top makes it II.
    r(f"item replace entity {P} hotbar.0 with air")
    r(f"ardanborn give {P} horn_of_gondor")
    xdo("key 1")
    nap(.3)
    rc()
    nap(.6)
    ok(amp(P, "strength") == 1, "Narya + Horn of Gondor: Strength II", f"amplifier {amp(P, 'strength')}")
    ring_off()
    nap(4)
    ok(amp(P, "strength") == 0, "Horn alone: Strength I", f"amplifier {amp(P, 'strength')}")
    r(f"effect clear {P}")

# ------------------------------------------------------------------ necklaces, backs and belts
if section("Dragon-scale, Oakenshield"):
    heritage("human")
    full()


    def blast():
        """One TNT blast 3 blocks away, on fresh ground: a crater would change the next blast."""
        r("fill -6 -64 -6 6 -61 6 grass_block", "fill -6 -60 -6 6 -55 6 air", "kill @e[type=item]")
        here()
        heal()
        nap(.6)
        before = hp(P)
        r("summon tnt 0.5 -60 3.5 {fuse:0}")
        nap(1)
        return (before or 0) - (hp(P) or 0)


    r(f"clear {P}")
    bare()
    # TNT's damage varies with where each blast falls: several, to average it out.
    plain = sum(blast() for _ in range(6))
    wearit("dragon_scale_of_smaug")
    less = sum(blast() for _ in range(6))
    near(less / plain if plain else 0, 0.7, "Dragon-scale: explosions deal 30% less", .05)
    r("fill -10 -64 -10 10 -61 10 grass_block replace air", "fill -10 -61 -10 10 -61 10 grass_block")

    wearit("oakenshield")
    k = num(r(f"attribute {P} minecraft:knockback_resistance modifier value get ardanborn:oakenshield_knockback"),
            r"is ([-\d.]+)")
    near(k, 0.25, "Oakenshield: knockback resistance +0.25")

if section("Horn of Boromir"):
    r(f"attribute {P} minecraft:max_health base set 20", f"effect clear {P}")
    wearit("horn_of_boromir")
    heal()
    nap(.6)
    r(f"damage {P} 15 minecraft:generic")
    nap(.3)
    has(P, "speed", "Horn of Boromir sounds below a third: Speed")
    has(P, "strength", "Horn of Boromir: Strength")
    r(f"effect clear {P}")
    heal()
    nap(.6)
    r(f"damage {P} 15 minecraft:generic")
    nap(.3)
    has(P, "strength", "Horn of Boromir: not again for 5 minutes", want=False)
    full()

if section("Belt of Goldberry"):
    wearit("belt_of_goldberry")
    r(f"effect clear {P}", "setblock 0 -60 0 water")
    nap(2.2)
    has(P, "regeneration", "Goldberry: Regeneration in water")
    r("fill -2 -60 -2 2 -59 2 air")
    nap(1.2)
    r(f"effect clear {P}")
    nap(2.2)
    has(P, "regeneration", "Goldberry: none out of water", want=False)

if section("Torc of Eorl"):
    wearit("torc_of_eorl")
    horse()
    nap(1.5)
    speed = num(r("attribute @e[tag=h,limit=1] minecraft:movement_speed modifier value get ardanborn:eorl_speed"),
                r"is ([-\d.]+)")
    near(speed, 0.15, "Torc: the horse runs 15% faster")
    before = hp("@e[tag=h,limit=1]")
    nap(8.5)
    gained = (hp("@e[tag=h,limit=1]") or 0) - (before or 0)
    ok(1.5 <= gained <= 3.5, "Torc: the horse is healed half a heart each 4s", f"+{gained}")
    unhorse()
    nap(1)

if section("Gems of Eregion"):
    wearit("gems_of_eregion")
    r(f"xp set {P} 0 points", f"xp set {P} 0 levels")
    for _ in range(20):
        r(f"summon experience_orb 0.5 -59 0.5 {{Value:5}}")
        nap(.15)
    nap(2)
    got = num(r(f"xp query {P} points"), r"has (\d+) experience points", int) or 0
    total = got + sum(7 + 2 * lv for lv in range(num(r(f"xp query {P} levels"), r"has (\d+) experience levels", int) or 0))
    near(total / 100, 1.2, "Gems of Eregion: 20% more experience", .08)

# ------------------------------------------------------------------ circlets
if section("circlets"):
    heritage("human")
    full()

    wearit("diadem_of_elwing")
    r("time set midnight")
    nap(1.5)
    s = attr("movement_speed")
    r("time set noon")
    nap(1.5)
    d = attr("movement_speed")
    near(s / d if s and d else 0, 1.1, "Elwing: 10% faster under the night sky")
    r("time set midnight")
    nap(1.2)
    heal()
    fall = hurt(10, "fall")
    near(fall, 5, "Elwing: falls hurt half at night")
    r("time set noon")

    wearit("winged_crown")
    v1("pillager")
    near(hit(10), 12, "Winged Crown: 20% more to pillagers")
    v1("zombie")
    near(hit(10), 10, "Winged Crown: not to zombies")

    wearit("crown_of_durin")
    v1("husk")
    near(dmg(10, "mob_attack"), 10, "Durin: full damage under the sky", .05)
    box()
    mob("husk")
    near(dmg(10, "mob_attack"), 8.5, "Durin: 15% less underground", .05)
    unbox()

    wearit("circlet_of_theoden")
    v1("husk")
    heal()
    for _ in range(4):
        r(f"damage {P} 2 minecraft:mob_attack by @e[tag=v,limit=1]")
        nap(.6)
    has(P, "resistance", "Théoden: Resistance after 4 hits")

    wearit("circlet_of_idril")
    r("kill @e[type=!player]", 'summon zombie 0.5 -60 -6.5 {Tags:["iz"],PersistenceRequired:1b}')
    face(0, 0)  # looking south, away from the zombie behind
    glowed = False
    for _ in range(10):  # the glow lasts 3 seconds from the moment it targets
        nap(.4)
        glowed = glowed or bool(ev("@e[tag=iz,limit=1]", "glowing"))
    ok(glowed, "Idril: a zombie behind you glows")
    r("kill @e[tag=iz]")

    wearit("circlet_of_galadriel")
    r(f"effect clear {P}", f"item replace entity {P} hotbar.0 with potion[potion_contents={{potion:\"minecraft:swiftness\"}}]")
    xdo("key 1")
    eat()
    nap(.5)
    d = num(r(f'data get entity {P} active_effects[{{id:"minecraft:speed"}}].duration'), r"data: (\d+)", int)
    ok(d is not None and 4300 <= d <= 4500, "Galadriel: a 3:00 potion lasts 3:45", f"{d} ticks")
    r(f"effect clear {P}")

# ------------------------------------------------------------------ tokens
if section("tokens"):
    wearit("star_glass_of_earendil")
    v1("spider")
    near(dmg(10, "mob_attack"), 5, "Star-glass: spiders deal half")

    wearit("brooch_of_bombadil")
    nap(1.3)
    has(P, "weaving", "Bombadil: Weaving")
    heal()
    before = hp(P)
    r(f"damage {P} 4 minecraft:freeze")
    ok(hp(P) == before, "Bombadil: frost does no harm")
    r(f"effect clear {P}")

    wearit("honey_pot_of_beorn")
    r(f"effect give {P} minecraft:hunger 3 255", f"item replace entity {P} hotbar.0 with honey_bottle")
    nap(3.2)
    f0 = food()
    xdo("key 1")
    eat()
    nap(.5)
    ok(food() - f0 == 12 or food() == 20, "Beorn: honey gives 12 hunger, not 6", f"{f0} -> {food()}")

    wearit("key_of_bag_end")
    r("gamerule keep_inventory false", f"xp set {P} 0 points", f"xp set {P} 30 levels")
    pts = 1395  # the points of 30 levels
    r(f"kill {P}")
    nap(.3)
    r("kill @e[type=experience_orb]")  # vanilla's own death orbs, apart from what is kept
    nap(2)  # the death screen's buttons wake after a second
    xdo("mousemove 427 284 click 1")  # Respawn
    nap(.5)
    r(f"execute as {P} run tp @s 0.5 -60 0.5")
    nap(3)
    got = num(r(f"xp query {P} levels"), r"has (\d+) experience levels", int)
    ok(got is not None and 21 <= got <= 22, "Bag End: half the experience is kept", f"level {got} (half of 30 levels is about 21)")
    r("gamerule keep_inventory true", "kill @e[type=item]", "kill @e[type=experience_orb]")

# ------------------------------------------------------------------ Elven Cloak and Unseen
if section("Elven Cloak"):
    setup()
    heritage("human")
    r(f"attribute {P} minecraft:max_health base set 20")
    full()
    wearit("elven_cloak_of_lorien")


    def stalked(distance):
        """Whether a zombie this far south of the sneaking tester comes for them within 5 seconds (it must close
        half the distance, so that a wandering zombie doesn't count)."""
        r("kill @e[type=!player]", f'summon zombie 0.5 -60 {0.5 + distance} {{Tags:["cz"],PersistenceRequired:1b}}')
        nap(5)
        z = num(r("data get entity @e[tag=cz,limit=1] Pos[2]"), r"\[[^,]+, [^,]+, (-?[\d.]+)d\]") or \
            num(r("data get entity @e[tag=cz,limit=1] Pos[2]"), r"data: (-?[\d.]+)d")
        r("kill @e[tag=cz]")
        return z is not None and z < 0.5 + distance / 2


    def stalk_check(distance, want, name):
        """stalked(), and if it comes out other than wanted, the best of three: a wandering zombie can stray
        into range and then notice the tester fairly."""
        got = [stalked(distance)]
        if got[0] != want:
            got += [stalked(distance), stalked(distance)]
        seen = sum(got) * 2 > len(got)
        ok(seen == want, name, f"seen {sum(got)} of {len(got)}")


    here()
    sneak(True)
    stalk_check(12, False, "Cloak: unseen at 12 blocks while sneaking")
    stalk_check(6, True, "Cloak: seen at 6 blocks")
    set_class("ranger")
    sneak(False)
    sneak(True)
    stalk_check(8, False, "Cloak + Ranger: unseen at 8 blocks")
    stalk_check(4, True, "Cloak + Ranger: seen at 4 blocks")
    set_class("cleric")
    sneak(False)

# ------------------------------------------------------------------ the Fisherman
if section("Fisherman"):
    bare()
    set_class("fisherman")


    def pool(biome):
        r("fill -8 -60 -4 8 -50 3 air", "fill -8 -63 4 8 -61 20 water", "fill -8 -60 4 8 -50 20 air",
          f"fillbiome -8 -64 4 8 -50 20 minecraft:{biome}")


    def fishes(n):
        r(f"clear {P}", "kill @e[type=fishing_bobber]")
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
        counts = {f: num(r(f"clear {P} minecraft:{f} 0"), r"Found (\d+)", int) or 0
                  for f in ("cod", "salmon", "pufferfish")}
        # The bait is in the off-hand; count only the tropical fish caught.
        caught = (num(r(f"clear {P} minecraft:tropical_fish 0"), r"Found (\d+)", int) or 0)
        left = num(r(f"data get entity {P} equipment.offhand.count"), r"data: (\d+)", int) or 0
        counts["tropical_fish"] = caught - left
        counts["bait_left"] = left
        return counts


    r("time set noon")
    pool("warm_ocean")
    n = 40
    c = fishes(n)
    fish = c["cod"] + c["salmon"] + c["pufferfish"] + c["tropical_fish"]
    print(f"  warm ocean: {c}")
    ok(c["bait_left"] == 64, "bait is not spent on ordinary catches", f"{c['bait_left']} left")
    if fish:
        prop(c["tropical_fish"] / fish, 0.85 * 0.25 + 0.02 * 0.75, fish, "warm ocean: about 23% tropical fish")
    pool("plains")
    r("fill -8 -63 4 8 -62 20 dirt", "fill -8 -61 4 8 -61 20 grass_block", f"clear {P}")
    set_class("cleric")
summary()
