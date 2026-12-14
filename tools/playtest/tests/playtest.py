"""Helpers for the playtests: RCON, the client, and checks. See ../README.md.

Each test script starts with `from playtest import *`. Two helpers are renamed from the Perl original, since their
names are Python keywords: `in` is `xdo` (send xdotool actions to the client) and `class` is `set_class`.
"""
import math
import os
import re
import socket
import struct
import subprocess
import sys
import time
from pathlib import Path

TESTS = Path(__file__).resolve().parent
TOOLS = TESTS.parent
ROOT = TOOLS.parent.parent
IN = TOOLS / "input"
RCON_PORT = 25576

P = "ClaudeTester"
# The tester's UUID as the four ints that NBT uses (Owner:[I;...]).
U = ",".join(str(n) for n in struct.unpack(">4i", bytes.fromhex("6a61bb62ecab30b993fc7949e87245b4")))

sys.stdout.reconfigure(line_buffering=True)

_passed = 0
_failed = []


# ------------------------------------------------------------------ RCON
def _connect():
    password = (ROOT / "run-test/.playtest/rcon").read_text().strip()
    sock = socket.create_connection(("127.0.0.1", RCON_PORT))
    _send(sock, 3, password)
    _receive(sock)
    return sock


def _send(sock, kind, body):
    data = body.encode()
    sock.sendall(struct.pack("<iii", 10 + len(data), 7, kind) + data + b"\0\0")


def _read(sock, n):
    buf = b""
    while len(buf) < n:
        chunk = sock.recv(n - len(buf))
        if not chunk:
            raise ConnectionError("rcon closed")
        buf += chunk
    return buf


def _receive(sock):
    (n,) = struct.unpack("<i", _read(sock, 4))
    packet = _read(sock, n)
    return packet[8:n - 2]


_sock = _connect()


def r(*commands):
    """Runs server commands; returns their output, one line per command, without colour codes."""
    out = []
    for command in commands:
        _send(_sock, 2, command)
        text = b""
        while True:
            part = _receive(_sock)
            text += part
            if len(part) < 4096:
                break
        out.append(text.decode("utf-8", "replace"))
    text = "\n".join(out)
    text = re.sub(r"§.", "", text)
    return re.sub(r"\x1b\[[\d;]*m", "", text)


def num(text, pattern, cast=float):
    """The first group of pattern in text (from r), as a number, or None."""
    m = re.search(pattern, text)
    return cast(m.group(1)) if m else None


# ------------------------------------------------------------------ checks
def nap(seconds):
    time.sleep(seconds)


def sect(name):
    print(f"\n== {name}")


# ONLY=name,name (from `run script:name,name`) runs only the sections whose names contain one of them.
_ONLY = [o.strip().lower() for o in os.environ.get("ONLY", "").split(",") if o.strip()]


def section(name):
    """Starts a section that ONLY may skip: `if section("name"):` with the section's code under it."""
    if _ONLY and not any(o in name.lower() for o in _ONLY):
        print(f"\n-- {name} (skipped)")
        return False
    sect(name)
    return True


def cooldowns():
    """The tester's ArdanBorn cooldowns as {name: seconds left}."""
    return {k: int(v) for k, v in re.findall(r"^(.+?): (\d+)s$", r(f"ardanborn cooldowns {P}"), re.M)}


def ready():
    """Clears the tester's ArdanBorn cooldowns, instead of waiting them out."""
    r(f"ardanborn cooldowns {P} clear")


def ok(cond, name, detail=""):
    global _passed
    if cond:
        _passed += 1
        print(f"ok   {name} {detail}")
    else:
        _failed.append(f"{name} {detail}")
        print(f"FAIL {name} {detail}")


def near(got, want, name, tol=0.03):
    """got is within tol (a fraction of want, or of 1 when want is 0), plus a little for rounding."""
    good = got is not None and abs(got - want) <= tol * (want or 1) + 0.011
    ok(good, name, f"got {got if got is not None else -999:.3f} want {want:.3f}")


def prop(got, p, n, name):
    """A rate from n tries is within 3.5 standard deviations of p."""
    sd = math.sqrt(p * (1 - p) / n)
    ok(abs(got - p) < 3.5 * sd, name, f"rate {got:.3f} want {p:.2f} n={n}")


def summary():
    print(f"\nPASS {_passed} FAIL {len(_failed)}")
    for f in _failed:
        print(f"  - {f}")


# ------------------------------------------------------------------ reading the world
def ev(target, effect):
    """The data of an effect on target, or '' if it has none."""
    o = r(f'data get entity {target} active_effects[{{id:"minecraft:{effect}"}}]')
    return o if "following entity data" in o else ""


def has(target, effect, name, want=True):
    e = ev(target, effect)
    ok(bool(e) == bool(want), name, "present" if e else "absent")


def hp(target="@e[tag=v,limit=1]"):
    return num(r(f"data get entity {target} Health"), r"data: ([\d.]+)f")


def cnt(query, at=""):
    """How many entities match query; at is an execute modifier for where it is counted from, e.g. f"at {P}"."""
    return num(r(f"execute {at} if entity {query}".replace("  ", " ")), r"(?i)count: (\d+)", int) or 0


def attr(name):
    return num(r(f"attribute {P} minecraft:{name} get"), r"is ([-\d.]+)")


def motion():
    o = r("data get entity @e[tag=v,limit=1] Motion")
    return [float(x) for x in re.findall(r"(-?[\d.]+(?:E-?\d+)?)d", o)]


def food():
    return num(r(f"data get entity {P} foodLevel"), r"data: (\d+)", int)


def amp(target, effect):
    """The amplifier of an effect on target: 0 for level I, -1 if it has none."""
    a = num(r(f'data get entity {target} active_effects[{{id:"minecraft:{effect}"}}].amplifier'), r"data: (\d+)", int)
    if a is not None:
        return a
    return 0 if ev(target, effect) else -1


def pdc(key):
    return num(r(f'data get entity {P} BukkitValues."ardanborn:{key}"'), r"data: ([\d.]+)")


def holds(item):
    return re.search(r"(?i)passed", r(f"execute if items entity {P} container.* {item}")) is not None


# ------------------------------------------------------------------ the tester
_SLOTS = {"head": "helmet", "chest": "chestplate", "legs": "leggings", "feet": "boots"}


def wear(armor_set=None, *pieces):
    """Wears pieces of a set (all four if none are named); "set:netherite" for that tier. No set: takes all off."""
    if not armor_set:
        r(f"clear {P}")
        nap(0.2)
        return
    tier = "diamond"
    if ":" in armor_set:
        armor_set, tier = armor_set.split(":", 1)
    wearall(armor_set, tier, *pieces)


def wearall(armor_set, tier="diamond", *pieces):
    pieces = pieces or ("head", "chest", "legs", "feet")
    r(f"clear {P}")
    for p in pieces:
        r(f"ardanborn give {P} {armor_set}_{tier}_{_SLOTS[p]}")
    for i, p in enumerate(pieces):
        r(f"item replace entity {P} armor.{p} from entity {P} hotbar.{i}")
    for i in range(len(pieces)):
        r(f"item replace entity {P} hotbar.{i} with air")
    nap(0.3)


def hold(item):
    """Puts an item in the first hotbar slot: "minecraft:..." by id and components, else one of ours by name."""
    r(f"item replace entity {P} hotbar.0 with air")
    if not item:
        return
    if ":" in item:
        r(f"item replace entity {P} hotbar.0 with {item}")
    else:
        r(f"ardanborn give {P} {item}")
    nap(0.15)


def heritage(ancestry):
    if ancestry == "human":
        ancestry = "none"
    out = r(f"heritage set {P} ancestry {ancestry}")
    nap(0.3)
    r(f"attribute {P} minecraft:armor modifier add t:z -1 add_multiplied_total",
      f"attribute {P} minecraft:max_health base set 400")
    return out


def set_class(name):
    r(f"heritage set {P} class {name}")
    nap(0.3)


def mob(kind, hp=1000, max=1000, x="0.5", z="4.5", nbt="", n=1, keep=False):
    """Summons n still, silent mobs tagged v (and new), with no armor or knockback resistance."""
    if not keep:
        r("kill @e[tag=v]")
    for _ in range(n):
        r(f'summon {kind} {x} -60 {z} {{Tags:["v","new"],NoAI:1b,Silent:1b,PersistenceRequired:1b,Health:{hp}f,'
          f'attributes:[{{id:"minecraft:max_health",base:{max}}},{{id:"minecraft:armor",base:0}},'
          f'{{id:"minecraft:knockback_resistance",base:0}}]{nbt}}}')
    nap(0.1)


def v1(*args, **kwargs):
    r("kill @e[type=!player]")
    nap(0.3)
    mob(*args, **kwargs)


def hit(amount, kind="player_attack"):
    """Damage dealt to the first mob by the tester's hit of this amount."""
    before = hp()
    o = r(f"damage @e[tag=v,limit=1] {amount} minecraft:{kind} by {P}")
    after = hp()
    if before is None or after is None:
        print(f"   hit: {o}")
        return None
    return before - after


def hurt(amount, kind, by=None):
    """Damage the tester takes from this amount."""
    nap(0.6)
    before = hp(P)
    r(f"damage {P} {amount} minecraft:{kind}" + (f" by {by}" if by else ""))
    return (before or 0) - (hp(P) or 0)


def heal():
    r(f"effect give {P} minecraft:instant_health 1 10")
    nap(0.1)


def dmg(amount, kind):
    heal()
    return hurt(amount, kind, "@e[tag=v,limit=1]")


def massrate(kind, effect, n):
    """The share of n mobs that have an effect after one hit each."""
    mob(kind, n=n)
    for _ in range(int(n / 25) + 1):
        r(f"execute as @e[tag=v,tag=!d,limit=25] run damage @s 4 minecraft:player_attack by {P}")
        r("tag @e[tag=v,tag=!d,limit=25] add d")
    nap(0.3)
    return cnt(f'@e[tag=v,nbt={{active_effects:[{{id:"minecraft:{effect}"}}]}}]') / n


def hrate(n, effect):
    """The share of n hits on the tester after which the attacker has an effect."""
    c = 0
    for i in range(1, n + 1):
        mob("husk")
        r(f"damage {P} 6 minecraft:mob_attack by @e[tag=v,limit=1]")
        if ev("@e[tag=v,limit=1]", effect):
            c += 1
        nap(0.42)
        if i % 20 == 0:
            heal()
    return c / n


def here():
    r(f"tp {P} 0.5 -60 0.5 0 0", f"effect clear {P}")
    nap(0.3)


def arrow(amount, kind="arrow", pdc=None):
    """Damage to the nearest mob from a projectile of the tester's, tagged with an ardanborn key if pdc is given."""
    r("kill @e[tag=ar]",
      f'summon {kind} 0.5 -58 -8 {{Tags:["ar"],NoGravity:1b,Owner:[I;{U}]'
      + (f',BukkitValues:{{"ardanborn:{pdc}":1b}}' if pdc else "") + "}")
    before = hp()
    damage_type = {"trident": "trident", "snowball": "thrown"}.get(kind, "arrow")
    r(f"damage @e[tag=v,limit=1,sort=nearest] {amount} minecraft:{damage_type} by @e[tag=ar,limit=1] from {P}")
    after = hp()
    r("kill @e[tag=ar]")
    return (before or 0) - (after or 0)


def horse():
    r("kill @e[tag=h]",
      'summon horse 0.5 -60 0.5 {Tags:["h"],Tame:1b,NoAI:1b,Health:40f,attributes:[{id:"minecraft:max_health",base:100}],'
      'equipment:{saddle:{id:"saddle",count:1}}}',
      f"ride {P} mount @e[tag=h,limit=1]")
    nap(0.5)


def unhorse():
    r(f"ride {P} dismount", "kill @e[tag=h]")
    here()


# ------------------------------------------------------------------ the client
def xdo(*actions):
    """Sends xdotool actions to the client, e.g. xdo('key e') or xdo('mousemove 427 240 click 1')."""
    subprocess.run([str(IN), *" ".join(actions).split()], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def rc():
    xdo("click 3")
    nap(0.4)


def eat():
    xdo("mousedown 3")
    nap(2.4)
    xdo("mouseup 3")
    nap(0.3)


def sneak(on):
    xdo("keydown shift" if on else "keyup shift")
    nap(0.4)


def face(yaw, pitch):
    r(f"tp {P} 0.5 -60 0.5 {yaw} {pitch}")
    nap(0.4)


def now():
    return time.time()


def since(start, seconds):
    """Waits until a wall-clock cooldown started at start (from now()) has run for this many seconds."""
    wait = start + seconds - now()
    if wait > 0:
        nap(wait)


def box():
    r("fill -4 -60 -4 4 -55 4 stone hollow", "fill -3 -60 -3 3 -60 3 air")
    nap(1.5)


def unbox():
    r("fill -4 -60 -4 4 -55 4 air")


def slot(n):
    """Shift-clicks hotbar slot n (from 1) of an open screen."""
    x = 285 + 36 * (n - 1)
    xdo(f"keydown shift mousemove {x} 374 sleep 0.25 click 1 sleep 0.25 keyup shift")


def smith(*give):
    """Smiths the first two (or three) hotbar items at a real table."""
    r(f"clear {P}", "setblock 0 -60 2 smithing_table", f"tp {P} 0.5 -60 0.5 0 35")
    for item in give:
        r(f"give {P} {item}" if item.startswith("minecraft:") else f"ardanborn give {P} {item}")
    nap(0.4)
    xdo("key 9")
    nap(0.2)
    xdo("click 3")
    nap(0.7)
    for i in range(1, len(give) + 1):
        slot(i)
    nap(0.3)
    xdo("keydown shift mousemove 463 187 sleep 0.3 click 1 sleep 0.3 keyup shift")
    nap(0.3)
    xdo("key Escape")
    nap(0.4)


def setup():
    # A tester saved dead (a lethal check that failed in an earlier run) joins on the death screen: respawn.
    for _ in range(8):
        h = hp(P)
        if h is None or h > 0:
            break
        nap(2)  # the death screen may still be loading, and its buttons wake only after a second
        xdo("mousemove 427 284 click 1")  # Respawn
        nap(1)
    # A heritage first, so the screen that opens on a first join is closed (or never opens) before testing.
    r(f"heritage set {P} ancestry dunedain", f"heritage set {P} class cleric")
    nap(0.5)
    r("difficulty normal", "time set noon", "weather clear", "gamerule natural_health_regeneration false",
      "gamerule keep_inventory true", f"gamemode survival {P}", f"attribute {P} minecraft:armor modifier remove t:z",
      f"attribute {P} minecraft:armor modifier add t:z -1 add_multiplied_total",
      f"attribute {P} minecraft:max_health base set 400", f"effect give {P} minecraft:instant_health 1 10",
      f"effect clear {P}", f"tp {P} 0.5 -60 0.5 0 0", "fillbiome -20 -61 -20 20 -50 20 minecraft:plains",
      "kill @e[type=!player]", "gamerule max_entity_cramming 0",
      f"attribute {P} minecraft:knockback_resistance base set 1", "setworldspawn 0 -60 0",
      f"ardanborn cooldowns {P} clear")  # none left over from an earlier script in the same session
    set_class("cleric")
    xdo("keyup shift")
    xdo("key 1")
    h = hp(P)
    if h is None or h <= 0:
        sys.exit("the player is dead: respawn first")
    # Ready only once a blow lands: past join and respawn protection, and the client done loading.
    for _ in range(30):
        before = hp(P)
        r(f"damage {P} 1 minecraft:generic")
        if before is not None and (hp(P) or before) < before:
            break
        nap(1)
    else:
        print("warning: the tester could not be hurt for 30 seconds; damage checks may fail")
    r(f"effect give {P} minecraft:instant_health 1 10")
