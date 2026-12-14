# Armor piece and full-set effects, for anyone and for the set's own people. Takes about 25 minutes.
from playtest import *

setup()


def duration(target, effect):
    """An effect's remaining duration in ticks, or None."""
    m = re.search(r"duration: (\d+)", ev(target, effect))
    return int(m.group(1)) if m else None


def ypos():
    return num(r(f"data get entity {P} Pos[1]"), r"data: (-?[\d.]+)")


if section("controls"):
    heritage("human")
    wear()
    hold("minecraft:diamond_sword")
    mob("husk")
    near(hit(10), 10, "control hit 10")
    mob("husk")
    near(dmg(10, "mob_attack"), 10, "control hurt 10")

if section("citadel"):
    la = 0
    for o in ("human", "dunedain"):
        own = o != "human"
        heritage(o)
        wear("citadel")
        r(f"effect give {P} minecraft:weakness 10")
        has(P, "weakness", f"{o} Steadfast blocks weakness", 0)
        r(f"effect clear {P}", f"effect give {P} minecraft:slowness 20")
        near(duration(P, "slowness"), 300 if own else 400, f"{o} Steadfast slowness duration", .03)
        r(f"effect clear {P}")
        wear("citadel")
        if own:
            since(la, 121)
        r(f"attribute {P} minecraft:max_health base set 20")
        heal()
        nap(.5)
        r(f"damage {P} 16 minecraft:generic")
        la = now()
        nap(.2)
        has(P, "strength", f"{o} Last Alliance strength")
        has(P, "speed", f"{o} Last Alliance speed")
        r(f"attribute {P} minecraft:max_health base set 400")
        heal()
        r(f"effect clear {P}")

if section("gondolin"):
    for o in ("human", "noldor"):
        own = o != "human"
        heritage(o)
        wear("gondolin")
        r(f"effect give {P} minecraft:blindness 10", f"effect give {P} minecraft:darkness 10")
        has(P, "blindness", f"{o} Unclouded blindness", 0)
        has(P, "darkness", f"{o} Unclouded darkness", 0)
        heal()
        near(hurt(10, "magic"), 7 if own else 8, f"{o} Spell-ward magic")
        heal()
        near(hurt(10, "wither"), 7 if own else 8, f"{o} Spell-ward wither")
        here()
        r("setblock 0 -61 0 snow_block")
        nap(.5)
        near(attr("movement_speed"), .1 * (1.2 if own else 1.1), f"{o} Helcaraxe speed on snow", .005)
        r("setblock 0 -61 0 grass_block")
        nap(.4)
        near(attr("movement_speed"), .1, f"{o} Helcaraxe off snow", .005)
        r("setblock 0 -61 0 stone", f"effect clear {P}")
        heal()
        near(hurt(5, "freeze"), 0, f"{o} Helcaraxe freeze immune")

if section("imladris"):
    fs = 0
    for o in ("human", "peredhil"):
        own = o != "human"
        heritage(o)
        wear("imladris")
        here()
        since(fs, 46)
        mob("husk")
        fs = now()
        a = dmg(10, "mob_attack")
        b = dmg(10, "mob_attack")
        near(a, 5, f"{o} Foresight first hit halved")
        near(b, 10, f"{o} Foresight second hit full")
        heal()
        near(hurt(20, "fall"), 5 if own else 10, f"{o} Soft Landing")
        r("time set midnight")
        nap(.3)
        heal()
        near(hurt(10, "generic"), 8.8, f"{o} Star-woven night sky")
        here()
        r("fill -4 -57 -4 4 -57 4 stone")
        nap(1)
        heal()
        near(hurt(10, "generic"), 8.8 if own else 10, f"{o} Star-woven under roof")
        r("fill -4 -57 -4 4 -57 4 air", "time set noon")
        r(f"effect clear {P}")
        heal()
        nap(.6)
        r(f"damage {P} 60 minecraft:generic")
        h = hp(P)
        nap(16.2)
        near(hp(P) - h, 5 if own else 4, f"{o} House of Elrond 16s heal (2 per 6/8s)", .4)
        # horse
        r("kill @e[tag=h]",
          'summon horse 0.5 -60 0.5 {Tags:["h"],Tame:1b,NoAI:1b,Health:40f,attributes:[{id:"minecraft:max_health",base:100}],'
          'equipment:{saddle:{id:"saddle",count:1}}}',
          f"ride {P} mount @e[tag=h,limit=1]")
        nap(.4)
        heal()
        near(hurt(10, "generic"), 8.5, f"{o} Rider's Grace rider")
        x = hp("@e[tag=h,limit=1]")
        r("damage @e[tag=h,limit=1] 10 minecraft:generic")
        y = hp("@e[tag=h,limit=1]")
        near(x - y, 8.5, f"{o} Rider's Grace mount")
        nap(10.2)
        z = hp("@e[tag=h,limit=1]")
        near(z - y, 4 if own else 0, f"{o} Rider's Grace mount heal 10s", .3)
        r(f"ride {P} dismount", "kill @e[tag=h]", f"tp {P} 0.5 -60 0.5 0 0")

if section("isengard"):
    for o in ("human", "uruk_hai"):
        own = o != "human"
        heritage(o)
        wear("isengard")
        nap(.3)
        prop(massrate("husk", "weakness", 200), .2 if own else .1, 200, f"{o} Dread")
        mob("husk")
        heal()
        b = hp()
        dmg(20, "mob_attack")
        near(b - hp(), 20 * (.25 if own else .15), f"{o} Spiked Plate reflect", .05)
        r(f"effect clear {P}")
        mob("husk", hp=5)
        r(f"damage @e[tag=v,limit=1] 50 minecraft:player_attack by {P}")
        nap(.2)
        has(P, "speed", f"{o} Fury's Tread speed on kill")
        r(f"effect clear {P}")
        r(f"attribute {P} minecraft:max_health base set 20")
        heal()
        nap(.5)
        attack_speed = attr("attack_speed")
        r(f"damage {P} 12 minecraft:generic")
        nap(.4)
        near(attr("attack_speed") / attack_speed, 1.2, f"{o} Berserker attack speed", .01)
        near(attr("movement_speed"), .11 if own else .1, f"{o} Berserker move speed", .01)
        r(f"effect give {P} minecraft:instant_health 1 5")
        nap(.4)
        near(attr("attack_speed") / attack_speed, 1, f"{o} Berserker ends", .01)
        r(f"attribute {P} minecraft:max_health base set 400")
        heal()

if section("carrock"):
    for o in ("human", "beorning"):
        own = o != "human"
        heritage(o)
        wear("carrock")
        nap(.4)
        near(attr("jump_strength"), .42 * 1.095, f"{o} Great Bounds day", .01)
        r("time set midnight")
        nap(.4)
        near(attr("jump_strength"), .42 * (1.162 if own else 1.095), f"{o} Great Bounds night", .01)
        r("time set noon")
        for night in (0, 1):
            r("time set midnight" if night else "time set noon")
            wear("carrock")
            every = 3 if night and own else 4
            seq = ""
            for _ in range(every):
                mob("husk", n=2)
                r(f"damage @e[tag=v,limit=1,sort=nearest] 10 minecraft:player_attack by {P}")
                nap(.2)
                untouched = cnt("@e[tag=v,nbt={Health:1000.0f}]")
                seq += "S" if untouched == 0 else "."
            ok(seq == "." * (every - 1) + "S", f"{o} Maul cadence {'night' if night else 'day'}", seq)
        r("time set noon", f"effect clear {P}")

if section("arkenstone"):


    def tnt():
        heal()
        nap(.6)
        b = hp(P)
        r("summon tnt 3.5 -60 0.5 {fuse:1}")
        nap(.8)
        d = b - hp(P)
        r("fill -8 -60 -8 8 -55 8 air", "fill -8 -61 -8 8 -61 8 grass_block", "fill -8 -63 -8 8 -62 8 dirt", "kill @e[type=item]")
        here()
        return d


    heritage("human")
    r(f"attribute {P} minecraft:knockback_resistance base set 1")
    wear()
    here()
    tnt0 = tnt()
    for o in ("human", "dwarf"):
        own = o != "human"
        heritage(o)
        r(f"attribute {P} minecraft:knockback_resistance base set 0")
        wear("arkenstone")
        here()
        near(attr("knockback_resistance"), .4, f"{o} Unmoved kb")
        near(tnt() / tnt0, .75, f"{o} Unmoved TNT", .05)
        near(attr("step_height"), .6, f"{o} Snowtread no step-up")
        here()
        box()
        heal()
        near(hurt(10, "generic"), 8.5 if own else 10, f"{o} Unmoved in deep")
        heal()
        # Unmoved's 15% in the deep stacks with Snowtread's half for Dwarves.
        near(hurt(10, "fall"), 4.25 if own else 10, f"{o} Snowtread deep fall")
        unbox()
        r("fill 0 -61 0 0 -61 0 stone")
        wear("arkenstone:netherite")
        here()
        nap(.4)
        near(attr("movement_speed"), .11 if own else .1, f"{o} Snowtread netherite stone speed", .005)
        r("setblock 0 -61 0 grass_block", f"attribute {P} minecraft:knockback_resistance base set 1")

if section("alqualonde"):
    for o in ("human", "teleri"):
        own = o != "human"
        heritage(o)
        wear("alqualonde")
        r("time set noon", "weather rain")
        here()
        nap(3)
        heal()
        near(hurt(10, "generic"), 8.8, f"{o} Swan-mail rain")
        r(f"damage {P} 100 minecraft:generic")
        b = hp(P)
        nap(10.1)
        near(hp(P) - b, 2 if own else 0, f"{o} Swan-mail heal 10s", .1)
        prop(hrate(80, "slowness"), .25 if own else .15, 80, f"{o} Undertow")
        heal()
        r(f"damage {P} 100 minecraft:generic")
        healed = 0
        nap(3.1)
        for _ in range(20):
            mob("husk")
            x = hp(P)
            r(f"damage @e[tag=v,limit=1] 4 minecraft:player_attack by {P}")
            if hp(P) - x >= 1.9:
                healed += 1
            nap(3.05)
        prop(healed / 20, .25 if own else .15, 20, f"{o} Song of the Sea")
        r("weather clear")
        nap(12)
        heal()
        near(hurt(10, "generic"), 10, f"{o} Swan-mail dry")
        for m in ("drowned", "guardian"):
            r("kill @e[tag=v]",
              f'summon {m} 0.5 -60 6.5 {{Tags:["v"],PersistenceRequired:1b,attributes:[{{id:"minecraft:movement_speed",base:0.0}}]}}')
            heal()
            b2 = hp(P)
            nap(5)
            near(b2 - hp(P), 0, f"{o} Friend of Osse {m} peaceful")
        r("kill @e[tag=v]")

if section("thorondor"):


    def lift(want, name):
        hits = 0
        for _ in range(6):
            mob("husk", n=20)
            r("execute as @e[tag=v] run data merge entity @s {NoAI:0b}",
              "execute as @e[tag=v] run attribute @s minecraft:movement_speed base set 0",
              "execute as @e[tag=v] run attribute @s minecraft:knockback_resistance base set 1")
            nap(.2)
            r(f"execute as @e[tag=v] run damage @s 4 minecraft:player_attack by {P}")
            most = 0
            for _ in range(8):
                most = max(most, cnt("@e[tag=v,x=-30,dx=60,z=-30,dz=60,y=-58.0,dy=5]"))
                nap(.03)
            hits += most
        prop(hits / 120, want, 120, name)


    for o in ("human", "great_eagle"):
        own = o != "human"
        heritage(o)
        wear("thorondor")
        here()
        n = 0
        for i in range(1, 61):
            mob("husk")
            r("data merge entity @e[tag=v,limit=1] {NoAI:0b}", "attribute @e[tag=v,limit=1] minecraft:movement_speed base set 0")
            r(f"damage {P} 6 minecraft:mob_attack by @e[tag=v,limit=1]")
            nap(.12)
            m = re.search(r"data: ([\d.]+)d", r("data get entity @e[tag=v,limit=1] Pos[2]"))
            if m and float(m.group(1)) > 4.6:
                n += 1
            nap(.4)
            if i % 20 == 0:
                heal()
        prop(n / 60, .25 if own else .15, 60, f"{o} Storm-feathers push")
        lift(.25 if own else .15, f"{o} Talon-grip lift")
        r("kill @e[type=!player]")
        nap(1.5)
        mob("husk")
        r(f"tp {P} 0.5 -60 0.5 0 0")
        nap(.8)
        has("@e[tag=v,limit=1]", "glowing", f"{o} Hawk-sight glow")


    # Hawk-sight's reach: 32 blocks and a 5-second mark, or 64 and 10 for an Eagle.
    def fresh_husk(z):
        """A husk at z, with the last one moved off first: a dying mob lingers a second and could take the mark."""
        r("tp @e[tag=v] 0.5 -100 0.5", "kill @e[tag=v]")
        mob("husk", z=z)


    for o in ("human", "great_eagle"):
        own = o != "human"
        heritage(o)
        wear("thorondor", "head")
        for z, name in (("20.5", "20 blocks"), ("48.5", "48 blocks")):
            fresh_husk(z)
            r(f"tp {P} 0.5 -60 0.5 0 0")
            nap(1)
            has("@e[tag=v,limit=1]", "glowing", f"{o} Hawk-sight at {name}", own or z == "20.5")
        m = num(ev("@e[tag=v,limit=1]", "glowing"), r"duration: (\d+)", int) or 0
        if own:
            ok(m > 100, f"{o} Hawk-sight mark lasts 10 s", f"{m} ticks left")
        else:
            fresh_husk("20.5")
            r(f"tp {P} 0.5 -60 0.5 0 0")
            nap(1)
            m = num(ev("@e[tag=v,limit=1]", "glowing"), r"duration: (\d+)", int) or 0
            ok(0 < m <= 100, f"{o} Hawk-sight mark lasts 5 s", f"{m} ticks left")
    r("kill @e[type=!player]")


    # Updraft: the Eagles' landing gust (husks 2.5 blocks off, counted when thrown past 3.5), and the leap for anyone.
    def ring():
        r("kill @e[type=!player]")
        for x, z in (("0.5", "3"), ("3", "0.5"), ("-2", "0.5")):
            mob("husk", x=x, z=z, keep=True)
        r("execute as @e[tag=v] run data merge entity @s {NoAI:0b}",
          "execute as @e[tag=v] run attribute @s minecraft:movement_speed base set 0")
        nap(.3)


    def peak(seconds):
        """The tester's highest y over the next few seconds."""
        top, end = -999, time.time() + seconds
        while time.time() < end:
            y = ypos()
            if y is not None:
                top = max(top, y)
            nap(.03)
        return top


    def thrown(y):
        """Drops the tester from y, and counts the husks thrown past 3.5 blocks from where they land."""
        r(f"tp {P} 0.5 {y} 0.5 0 0")
        nap(2.5)
        return cnt("@e[tag=v,distance=3.5..]", "positioned 0.5 -60 0.5")


    for o in ("human", "great_eagle"):
        own = o != "human"
        heritage(o)
        wear("thorondor", "feet")
        r("kill @e[type=!player]", f"tp {P} 0.5 -60 0.5 0 0")
        nap(9)
        # Walking off a one-block step and sneaking before landing is no leap, and spends nothing.
        r("fill -1 -60 -1 1 -60 1 stone", f"tp {P} 0.5 -59 0.5 0 0")
        nap(1)
        xdo("keydown w")
        for _ in range(200):
            y = ypos()
            if y is not None and y < -59.05:
                break
            nap(.02)
        sneak(1)
        top = peak(.8)
        xdo("keyup w")
        sneak(0)
        r("fill -1 -60 -1 1 -60 1 air")
        ok(top <= -59.0, f"{o} no Updraft leap stepping down a block", f"peak {top}")
        r(f"tp {P} 0.5 -60 0.5 0 0")
        nap(.5)
        xdo("keydown space sleep 0.1 keyup space")
        nap(.15)
        sneak(1)
        top = peak(1.2)
        sneak(0)
        ok(top > -58.2, f"{o} Updraft leap from a jump", f"peak {top}")
        nap(8.5)
        t = now()
        ring()
        c = thrown(-50)
        ok(c == (3 if own else 0), f"{o} Updraft gust on a 10-block landing", f"thrown {c} of 3")
        r(f"tp {P} 0.5 -45 0.5 0 0")
        nap(.8)
        y0 = ypos()
        sneak(1)
        nap(.3)
        y1 = ypos()
        sneak(0)
        nap(2)
        ok(y0 is not None and y1 is not None and y1 > y0 - 1.5, f"{o} Updraft leap in a fall", f"y {y0} then {y1}")
        if not own:
            continue
        ring()
        c = thrown(-50)
        ok(c == 0, f"{o} no Updraft gust within 8s", f"thrown {c} of 3")
        since(t, 8.5)
        ring()
        c = thrown(-58)
        ok(c == 0, f"{o} no Updraft gust from a 2-block drop", f"thrown {c} of 3")
        r("kill @e[type=!player]")
        thrown(-50)
        ring()
        c = thrown(-50)
        ok(c == 3, f"{o} a landing with no foes spends no Updraft gust", f"thrown {c} of 3")
        # A shallow glide keeps the fall distance at 1, so only the glide counts. The husks are summoned about the tester
        # just before landing.
        nap(8.5)
        r("kill @e[type=!player]", f"tp {P} 0.5 -50 0.5 0 5")
        nap(.3)
        xdo("keydown space sleep 0.1 keyup space sleep 0.15 keydown space sleep 0.1 keyup space")
        nap(.6)
        glided = "1b" in r(f"data get entity {P} FallFlying")
        fall = None
        placed = False
        still = ('{Tags:["v"],PersistenceRequired:1b,Silent:1b,attributes:[{id:"minecraft:movement_speed",base:0},'
                 '{id:"minecraft:knockback_resistance",base:0}]}')
        for _ in range(200):
            y = ypos()
            if y is None:
                break
            if not placed and y < -58.6:
                fall = num(r(f"data get entity {P} fall_distance"), r"data: ([\d.]+)")
                r(*(f"execute at {P} run summon husk {at} {still}" for at in ("~ -60 ~3", "~2.5 -60 ~", "~-2.5 -60 ~")))
                placed = True
            if placed and y <= -59.99:
                break
            nap(.03)
        nap(1.5)
        c = cnt("@e[tag=v,distance=3.6..]", f"at {P}")
        ok(glided and c == 3, f"{o} Updraft gust on a glide landing",
           f"glided {'yes' if glided else 'no'}, fall distance {fall if fall is not None else '?'}, thrown {c} of 3")
    r("kill @e[type=!player]")
    wear()
    here()

if section("lorien"):
    for o in ("human", "silvan"):
        own = o != "human"
        for biome in ("plains", "forest"):
            r(f"fillbiome -20 -61 -20 20 -50 20 minecraft:{biome}")
            heritage(o)
            wear("lorien")
            here()
            near(attr("step_height"), .6, f"{o} Bough-runner no step-up")
            heal()
            near(hurt(10, "fall"), 5, f"{o} Bough-runner {biome} fall")
            if biome == "plains":
                r(f"effect clear {P}", f"tp {P} 0.5 -40 0.5")
                nap(.3)
                sneak(True)
                sneak(False)
                has(P, "slow_falling", f"{o} Bough-runner sneak in the air", 1 if own else 0)
                nap(4)
                here()
            if not own:
                def exh():
                    return num(r(f"data get entity {P} foodExhaustionLevel"), r"data: ([\d.]+)") or 0
                e0 = exh()
                xdo("keydown ctrl keydown w")
                nap(2)
                xdo("keyup w keyup ctrl")
                ex = (exh() - e0) % 4  # exhaustion wraps at 4
                ok(ex < .05 if biome == "forest" else ex > .1, f"{o} Bough-runner {biome} sprint hunger", ex)
                here()
            n = 0
            for i in range(1, 81):
                mob("husk")
                b = hp(P)
                r(f"damage {P} 6 minecraft:mob_attack by @e[tag=v,limit=1]")
                if b - hp(P) < .1:
                    n += 1
                nap(.42)
                if i % 20 == 0:
                    heal()
            prop(n / 80, .15 if biome == "forest" else .10, 80, f"{o} Elusive {biome}")
            forest_bonus = 1.2 if own and biome == "forest" else 1
            mob("husk", z="25.5")
            r(f"effect clear {P}")
            d = arrow(10)
            near(d, 10 * (1.2 if own else 1.1) * forest_bonus, f"{o} Far-sighted {biome} 25 blocks")
            e = ev(P, "speed")
            m = re.search(r"amplifier: (\d)", e)
            print(f"   Leaf-light {biome} amp {m.group(1) if m else 0}")
            ok(e != "", f"{o} Leaf-light {biome} speed")
            mob("husk", z="10.5")
            near(arrow(10), 10 * forest_bonus, f"{o} Far-sighted near {biome}")
        n = 0
        for _ in range(60):
            mob("husk")
            mob("husk", keep=True, z="8.5")
            arrow(10)
            if cnt("@e[tag=v,nbt=!{Health:1000.0f}]") > 1:
                n += 1
        prop(n / 60, .25 if own else .15, 60, f"{o} Galadhrim Volley")
    r("fillbiome -20 -61 -20 20 -50 20 minecraft:plains")

if section("mithril"):
    for o in ("human", "hobbit"):
        own = o != "human"
        heritage(o)
        wear("mithril", "chest")
        here()
        mob("husk")
        near(dmg(20, "mob_attack"), 20 * (.6 if own else .7), f"{o} Mithril coat big hit")
        near(dmg(6, "mob_attack"), 6, f"{o} Mithril coat small hit")
        wear("mithril")
        here()
        mob("husk")
        near(dmg(6, "mob_attack"), 6 * (.88 if own else .9), f"{o} Fellowship")
        mob("zombie")
        near(arrow(0.01, "snowball"), 4 if own else 2, f"{o} Stone's Throw snowball")

if section("edoras"):
    for o in ("human", "rohirrim"):
        own = o != "human"
        heritage(o)
        wear("edoras")
        here()
        attack_speed = attr("attack_speed")
        horse()
        near(attr("attack_speed") / attack_speed, 1.25 if own else 1.15, f"{o} Firm in the Saddle", .01)
        mob("skeleton")
        heal()
        r('summon arrow 0.5 -50 8 {Tags:["ar"],NoGravity:1b}')
        nap(.5)
        b = hp(P)
        r(f"damage {P} 10 minecraft:arrow by @e[tag=ar,limit=1] from @e[tag=v,limit=1]")
        near(b - hp(P), 8, f"{o} Horsetail Crest rider")
        hb = hp("@e[tag=h,limit=1]")
        r("damage @e[tag=h,limit=1] 10 minecraft:arrow by @e[tag=ar,limit=1] from @e[tag=v,limit=1]")
        near(hb - hp("@e[tag=h,limit=1]"), 8 if own else 10, f"{o} Horsetail Crest mount")
        r("kill @e[tag=ar]")
        unhorse()

if section("Death! ramp"):
    for o in ("human", "rohirrim"):
        heritage(o)
        wear()
        nap(11)
        wear("edoras")
        here()
        hold("minecraft:diamond_sword")
        horse()
        r("kill @e[tag=v]")
        s = ""
        for k in range(9):
            z = 30.5 + k * 2
            mob("husk", keep=True, z=z)
            r("tag @e[tag=new] remove old")
            r("tag @e[tag=v] remove v", "tag @e[tag=new,sort=nearest,limit=1] add cur",
              f"execute positioned 0.5 -60 {z} run tag @e[type=husk,distance=..0.6] add v")
            x = hp()
            r(f"damage @e[tag=v,limit=1] 10 minecraft:player_attack by {P}")
            s += f"{x - hp():.1f} "
            r("tag @e[tag=v] remove v", 'summon husk 0.5 -60 4.5 {Tags:["k"],NoAI:1b,Health:1f}',
              f"damage @e[tag=k,limit=1] 50 minecraft:player_attack by {P}")
            nap(.2)
        print(f"  {o} {s}")
        want = ("10.0 10.4 10.8 11.2 11.6 12.0 12.0 12.0 12.0 " if o == "human"
                else "12.0 12.4 12.8 13.2 13.6 14.0 14.4 14.8 14.8 ")
        ok(s == want, f"{o} Death! ramp")
        unhorse()
    r("kill @e[type=!player]")

if section("spell-ward, real sources"):


    def src(kind):
        """Damage the tester takes from a real source of magic harm."""
        here()
        heal()
        nap(1)
        b = hp(P)
        if kind == "fangs":
            r("summon evoker_fangs 0.5 -60 0.5 {Warmup:0}")
            nap(1.4)
        elif kind == "fireball":
            r("summon dragon_fireball 0.5 -58 0.5 {Motion:[0.0,-0.3,0.0],acceleration_power:0.1d}")
            nap(2.2)
        else:
            r(f'summon {kind} 0.5 -57.5 0.5 {{Motion:[0.0,-0.8,0.0],Item:{{id:"{kind}",count:1,'
              f'components:{{"minecraft:potion_contents":{{potion:"minecraft:harming"}}}}}}}}')
            nap(1.6)
        d = b - hp(P)
        r("kill @e[type=!player]")
        return d


    for kind in ("splash_potion", "lingering_potion", "fireball", "fangs"):
        heritage("human")
        wear()
        control = src(kind)
        for o in ("human", "noldor"):
            heritage(o)
            wear("gondolin")
            g = src(kind)
            ok(control > 0 and abs(g / control - (.8 if o == "human" else .7)) < .02, f"{o} Spell-ward {kind}",
               f"{control} -> {g}")
summary()
