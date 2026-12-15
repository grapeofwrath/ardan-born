"""Loot survey: places real structures, opens every container that can hold the items surveyed, and records what was found.

    WORLD=survey-world KIND=rings  N=10 REFRESH=10 python3 tools/playtest/survey/survey.py [structure ...]
    WORLD=survey-world KIND=relics N=10 REFRESH=10 python3 tools/playtest/survey/survey.py [structure ...]
    WORLD=survey-world KIND=trials N=10 python3 tools/playtest/survey/survey.py

Run it in the playtest shell (xdotool, for the vaults), with the server and client up on a throwaway *normal* world
(mansions and mineshafts can't be placed in the flat test world): see README.md here. Each structure is placed with
`/place structure` in its own 384x384 area; containers are found in the saved region files, opened on the server
(the same loot event as a player opening them), then refreshed REFRESH times by setting their loot table again.
Vaults, plain and ominous, are opened by the tester with a key, once each. Unique items are released before every pass.
Results go to `results-<KIND>.json` beside this script (resumed if it exists).
"""
import json
import os
import re
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "tests"))
sys.path.insert(0, str(Path(__file__).resolve().parent))
from playtest import P, ROOT, cnt, nap, r, rc, setup  # noqa: E402
import anvil  # noqa: E402

KIND = os.environ.get("KIND", "rings")
WORLD = ROOT / "run-test" / os.environ.get("WORLD", "survey-world") / "dimensions/minecraft"
R = 192  # loaded half-size (blocks), in four forceloads of 12x12 chunks

RINGS = [("ardanborn:ring", i) for i in ("seven", "nine", "narya", "nenya", "vilya", "one")]
RELICS = [("ardanborn:item", i) for i in ("palantir", "red_arrow", "horn_of_ulumuri", "stone_of_erech",
                                          "dragon_helm_of_dor_lomin", "dragon_scale_shield", "boots_of_beren", "silmaril")]
VAULTS = ("chests/trial_chambers/reward", "chests/trial_chambers/reward_ominous")
if KIND == "rings":
    ITEMS = RINGS
    UNIQUE = ["narya", "nenya", "vilya", "one"]
    # (label, structure, dimension, y, loot tables that may hold them, z row)
    TYPES = [
        ("Ancient city", "ancient_city", "overworld", -27, ("chests/ancient_city",), 0),
        ("Stronghold", "stronghold", "overworld", 30, ("chests/stronghold",), 2000),
        ("Woodland mansion", "mansion", "overworld", 64, ("chests/woodland_mansion",), 4000),
        ("Abandoned mineshaft", "mineshaft", "overworld", 0, ("chests/abandoned_mineshaft",), 6000),
        ("Trial chambers (ominous vaults)", "trial_chambers", "overworld", -30, ("chests/trial_chambers/reward_ominous",), 8000),
        ("Bastion remnant", "bastion_remnant", "the_nether", 40, ("chests/bastion",), 0),
        ("Nether fortress", "fortress", "the_nether", 64, ("chests/nether_bridge",), 2000),
        ("End city", "end_city", "the_end", 60, ("chests/end_city_treasure",), 0),
    ]
elif KIND == "trials":
    # Every vault, plain and ominous, opened once with its key; rings and relics both counted.
    ITEMS = RINGS + RELICS
    UNIQUE = ["narya", "nenya", "vilya", "one", "silmaril"]
    TYPES = [("Trial chambers", "trial_chambers", "overworld", -30, VAULTS, 20000)]
else:
    ITEMS = RELICS
    UNIQUE = ["silmaril"]
    TYPES = [
        ("Ancient city", "ancient_city", "overworld", -27, ("chests/ancient_city",), 0),
        ("Stronghold", "stronghold", "overworld", 30, ("chests/stronghold",), 2000),
        ("Woodland mansion", "mansion", "overworld", 64, ("chests/woodland_mansion",), 4000),
        ("Igloo", "igloo", "overworld", 64, ("chests/igloo_chest",), 6000),
        ("Shipwreck", "shipwreck", "overworld", 50, ("chests/shipwreck_treasure",), 8000),
        ("Ocean ruin (cold)", "ocean_ruin_cold", "overworld", 50, ("chests/underwater_ruin",), 10000),
        ("Ocean ruin (warm)", "ocean_ruin_warm", "overworld", 50, ("chests/underwater_ruin",), 12000),
        ("Pillager outpost", "pillager_outpost", "overworld", 64, ("chests/pillager_outpost",), 14000),
        ("Plains village", "village_plains", "overworld", 64, ("chests/village/village_plains_house",), 16000),
        ("Trial chambers (vaults)", "trial_chambers", "overworld", -30, VAULTS, 18000),
        ("Bastion remnant (treasure)", "bastion_remnant", "the_nether", 40, ("chests/bastion_treasure",), 0),
        ("End city", "end_city", "the_end", 60, ("chests/end_city_treasure",), 0),
    ]


def inn(dim, cmd):
    return r(f"execute in minecraft:{dim} run {cmd}")


def pred(item):
    key, name = item
    return f'*[custom_data~{{PublicBukkitValues:{{"{key}":"{name}"}}}}]'


def count(text):
    m = re.search(r"count: (\d+)", text, re.I)
    return int(m.group(1)) if m else 0


def place(label, structure, dim, y, x, z):
    """Places the structure, retrying elsewhere where it needs certain ground (End islands, mansions)."""
    retry = dim == "the_end" or structure == "mansion"
    tries = [(x + dx, z + dz) for dx in range(0, 2500, 250) for dz in (0, 500, -500, 1000, -1000)] if retry else [(x, z)]
    out = ""
    for px, pz in tries:
        inn(dim, "forceload remove all")
        for qx in (px - R, px):
            for qz in (pz - R, pz):
                inn(dim, f"forceload add {qx} {qz} {qx + R - 1} {qz + R - 1}")
        # What the world made here on its own (a natural structure in the area), so it isn't counted
        r("save-all flush")
        before = {(be["x"], be["y"], be["z"]) for be in block_entities(dim, px, pz)}
        inn(dim, "tag @e[type=chest_minecart] add pre")
        out = inn(dim, f"place structure minecraft:{structure} {px} {y} {pz}")
        if "Generated" in out:
            return px, pz, out, before
    raise RuntimeError(f"{label}: {out}")


def regions(dim, px, pz):
    d = WORLD / dim / "region"
    names = {f"r.{(px + dx) >> 9}.{(pz + dz) >> 9}.mca" for dx in (-R, R) for dz in (-R, R)}
    return [d / n for n in names if (d / n).exists()]


def block_entities(dim, px, pz):
    for f in regions(dim, px, pz):
        for c in anvil.chunks(f):
            for be in c.get("block_entities", []):
                if abs(be["x"] - px) <= R and abs(be["z"] - pz) <= R:
                    yield be


def block_containers(dim, px, pz, tables, before):
    """Containers with one of the loot tables, and vaults whose loot table is one of them, that the placing made."""
    found = []
    for be in block_entities(dim, px, pz):
        if (be["x"], be["y"], be["z"]) in before:
            continue
        vault = be.get("id") == "minecraft:vault"
        if KIND == "trials" and not vault:
            continue
        t =(be.get("config", {}).get("loot_table", "minecraft:chests/trial_chambers/reward") if vault
             else be.get("LootTable"))
        if t and any(t.removeprefix("minecraft:") == p or (not vault and t.removeprefix("minecraft:").startswith(p))
                     for p in tables):
            found.append((be["id"], be["x"], be["y"], be["z"], t))
    return found


def found_in(dim, target):
    out = []
    for item in ITEMS:
        if target.startswith("block"):
            out += [item[1]] * count(inn(dim, f"execute if items {target} container.* {pred(item)}"))
        else:
            out += [item[1]] * count(inn(dim, f"execute as {target[7:]} if items entity @s container.* {pred(item)}"))
    return out


def unpack(dim, target):
    if target.startswith("block"):
        inn(dim, f"execute if items {target} container.* *")
    else:
        inn(dim, f"execute as {target[7:]} if items entity @s container.* *")


def open_vault(x, y, z, ominous):
    """The tester stands on the vault and uses a key on it; counts what it dispenses."""
    key = "ominous_trial_key" if ominous else "trial_key"
    r(f"clear {P}", "kill @e[type=item]",
      f"fill {x} {y + 1} {z} {x} {y + 2} {z} air",
      f"execute in minecraft:overworld run tp {P} {x}.5 {y + 1} {z}.5 0 90",
      f"item replace entity {P} weapon.mainhand with minecraft:{key}")
    nap(2)
    rc()
    nap(10)
    got = []
    for item in ITEMS:
        n = count(r(f"execute if items entity {P} container.* {pred(item)}"))
        n += cnt(f'@e[type=item,x={x},y={y},z={z},distance=..8,nbt={{Item:{{components:{{"minecraft:custom_data":{{PublicBukkitValues:{{"{item[0]}":"{item[1]}"}}}}}}}}}}]')
        got += [item[1]] * n
    took = not count(r(f"execute if items entity {P} weapon.mainhand minecraft:{key}"))
    return got, took


def release():
    for u in UNIQUE:
        r(f"ardanborn ring release {u}")


def main():
    base = int(os.environ.get("BASE", 500000))
    n = int(os.environ.get("N", 10))
    refresh = int(os.environ.get("REFRESH", 10))
    out = Path(__file__).parent / f"results-{KIND}.json"
    results = json.loads(out.read_text()) if out.exists() else []
    done = {(row["type"], row["n"]) for row in results}
    setup()
    r(f"gamemode survival {P}", "gamerule keep_inventory true", f"effect give {P} resistance infinite 4 true",
      f"effect give {P} fire_resistance infinite 0 true", f"effect give {P} water_breathing infinite 0 true")
    only = sys.argv[1:]
    for label, structure, dim, y, tables, zrow in TYPES:
        if only and structure not in only:
            continue
        for i in range(n):
            if (label, i + 1) in done:
                continue
            release()
            x0 = base + 3000 * i
            z0 = base + zrow * (3 if dim == "the_end" or structure == "mansion" else 1)
            t0 = time.time()
            try:
                px, pz, msg, before = place(label, structure, dim, y, x0, z0)
            except RuntimeError as e:
                print("FAILED", e, flush=True)
                continue
            r("save-all flush")
            boxes = []  # (name, target or None, refill command or None)
            first = []
            if structure == "mineshaft":
                sel = f"type=chest_minecart,tag=!pre,x={px - R},y=-64,z={pz - R},dx={2 * R},dy=400,dz={2 * R}"
                inn(dim, "tag @e remove seen")
                k = 0
                while "Test passed" in inn(dim, f"execute if entity @e[{sel},tag=!seen]"):
                    tag = f"cart{k}"
                    inn(dim, f"tag @e[{sel},tag=!seen,limit=1] add {tag}")
                    inn(dim, f"tag @e[tag={tag}] add seen")
                    boxes.append((tag, f"entity @e[tag={tag},limit=1]",
                                  f'data merge entity @e[tag={tag},limit=1] {{Items:[],LootTable:"minecraft:{tables[0]}"}}'))
                    k += 1
            else:
                for kind, x, yy, z, t in block_containers(dim, px, pz, tables, before):
                    if kind == "minecraft:vault":
                        got, took = open_vault(x, yy, z, t.endswith("ominous"))
                        if not took:
                            print(f"  !! vault at {x} {yy} {z} did not take the key", flush=True)
                        boxes.append((f"vault {x} {yy} {z} {t.split('/')[-1]}", None, None))
                        first.append(got)
                    else:
                        boxes.append((f"{x} {yy} {z} {t.split('/')[-1]}", f"block {x} {yy} {z}",
                                      f'data merge block {x} {yy} {z} {{Items:[],LootTable:"{t}"}}'))
            for name, tgt, _ in boxes:
                if tgt:
                    unpack(dim, tgt)
                    first.append(found_in(dim, tgt))
            # vaults were recorded as they were opened; keep containers and results in the same order
            boxes = [b for b in boxes if not b[1]] + [b for b in boxes if b[1]]
            passes = [first]
            if any(b[2] for b in boxes):
                for _ in range(refresh):
                    release()
                    got = []
                    for name, tgt, refill in boxes:
                        if not refill:
                            got.append(None)
                            continue
                        inn(dim, refill)
                        unpack(dim, tgt)
                        got.append(found_in(dim, tgt))
                    passes.append(got)
            if structure == "mineshaft":
                inn(dim, "kill @e[type=chest_minecart,tag=!pre]")
            inn(dim, "forceload remove all")
            row = {"type": label, "n": i + 1, "where": msg.split(" at ")[-1], "dim": dim,
                   "containers": [b[0] for b in boxes], "passes": passes, "seconds": round(time.time() - t0)}
            results.append(row)
            out.write_text(json.dumps(results))
            rolls = sum(1 for ps in passes for c in ps if c is not None)
            hits = sum(1 for ps in passes for c in ps if c)
            print(json.dumps({"type": label, "n": i + 1, "containers": len(boxes),
                              "first_found": sum(1 for c in first if c), "rolls": rolls, "rolls_found": hits,
                              "s": row["seconds"]}), flush=True)
    print("done", out)


main()
