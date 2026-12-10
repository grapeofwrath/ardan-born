#!/usr/bin/env python3
"""Build Blockbench preview models for ArdanBorn's worn armor.

For each armor set under assets/ardanborn/textures/entity/equipment/ in a resource
pack, this writes one .bbmodel: a player with the vanilla humanoid armor cubes over it
(helmet, chestplate, leggings, boots, at the game's own sizes and UV layout).

The armor textures are linked by path, not copied, so painting in Blockbench and
saving the texture writes straight back to the resource pack PNG.

    python3 tools/blockbench/armor_preview.py                  # every set
    python3 tools/blockbench/armor_preview.py alqualonde_turtle_scute
    python3 tools/blockbench/armor_preview.py --skin path/to/skin.png

In the repo it reads resourcepack/ and writes to build/blockbench/. Placed in an
unzipped pack, beside pack.mcmeta, it reads that pack and writes to blockbench/
there. --pack and --out choose other folders. Leather base textures show undyed
(grey); the game tints them. tools/blockbench/kit zips it up to hand out.
"""

import argparse
import base64
import json
import struct
import uuid
import zlib
from pathlib import Path

HERE = Path(__file__).resolve().parent
if (HERE / "pack.mcmeta").exists():  # handed out, inside an unzipped pack
    PACK, OUT = HERE, HERE / "blockbench"
else:  # in the repo
    PACK, OUT = HERE.parents[1] / "resourcepack", HERE.parents[1] / "build/blockbench"
EQUIPMENT_IN_PACK = Path("assets/ardanborn/textures/entity/equipment")
EQUIPMENT = PACK / EQUIPMENT_IN_PACK

# Player parts in Blockbench space (pixels, feet at y=0, face to the north).
# (name, from, to, skin uv, second-layer uv)
PLAYER = [
    ("Head", [-4, 24, -4], [4, 32, 4], (0, 0), (32, 0)),
    ("Body", [-4, 12, -2], [4, 24, 2], (16, 16), (16, 32)),
    ("Right Arm", [4, 12, -2], [8, 24, 2], (40, 16), (40, 32)),
    ("Left Arm", [-8, 12, -2], [-4, 24, 2], (32, 48), (48, 48)),
    ("Right Leg", [-0.1, 0, -2], [3.9, 12, 2], (0, 16), (0, 32)),
    ("Left Leg", [-3.9, 0, -2], [0.1, 12, 2], (16, 48), (0, 48)),
]
SECOND_LAYER = {"Head": 0.5}  # hat; the rest of the outer skin layer is 0.25

PARTS = {name: (f, t) for name, f, t, _, _ in PLAYER}

# Vanilla humanoid armor: (piece, texture layer, [(part, uv, inflate, mirror)]).
# Helmet, chestplate and boots use the outer mesh (1.0); leggings the inner (0.5).
ARMOR = [
    ("Helmet", "humanoid", [
        ("Head", (0, 0), 1.0, False),
        ("Head", (32, 0), 1.5, False),
    ]),
    ("Chestplate", "humanoid", [
        ("Body", (16, 16), 1.0, False),
        ("Right Arm", (40, 16), 1.0, False),
        ("Left Arm", (40, 16), 1.0, True),
    ]),
    ("Leggings", "humanoid_leggings", [
        ("Body", (16, 16), 0.5, False),
        ("Right Leg", (0, 16), 0.5, False),
        ("Left Leg", (0, 16), 0.5, True),
    ]),
    ("Boots", "humanoid", [
        ("Right Leg", (0, 16), 1.0, False),
        ("Left Leg", (0, 16), 1.0, True),
    ]),
]
OVERLAY_GAP = 0.02  # leather overlays sit a hair outside the base so they don't flicker


def uid():
    return str(uuid.uuid4())


def box_faces(size, offset, mirror, texture):
    """Face UVs as Blockbench lays out box UV."""
    w, h, d = (int(s) for s in size)
    u, v = offset
    faces = {
        "east": [0, d, d, h],
        "west": [d + w, d, d, h],
        "up": [d + w, d, -w, -d],
        "down": [d + w * 2, 0, -w, d],
        "south": [d * 2 + w, d, w, h],
        "north": [d, d, w, h],
    }
    if mirror:
        faces["east"][0], faces["west"][0] = faces["west"][0], faces["east"][0]
        for f in faces.values():
            f[0] += f[2]
            f[2] = -f[2]
    return {
        name: {"uv": [u + fu, v + fv, u + fu + fw, v + fv + fh], "texture": texture}
        for name, (fu, fv, fw, fh) in faces.items()
    }


def cube(name, frm, to, uv, inflate, texture, mirror=False):
    size = [b - a for a, b in zip(frm, to)]
    return {
        "name": name,
        "box_uv": True,
        "rescale": False,
        "locked": False,
        "render_order": "default",
        "allow_mirror_modeling": True,
        "from": frm,
        "to": to,
        "autouv": 0,
        "color": 0,
        "inflate": inflate,
        "origin": [0, 0, 0],
        "uv_offset": list(uv),
        "mirror_uv": mirror,
        "faces": box_faces(size, uv, mirror, texture),
        "type": "cube",
        "uuid": uid(),
    }


def group(name, children, visible=True, locked=False):
    return {
        "name": name,
        "origin": [0, 0, 0],
        "color": 0,
        "uuid": uid(),
        "export": True,
        "mirror_uv": False,
        "isOpen": False,
        "locked": locked,
        "visibility": visible,
        "autouv": 0,
        "children": children,
    }


def png_data_url(data):
    return "data:image/png;base64," + base64.b64encode(data).decode()


def mannequin_png():
    """A plain grey 64x64 skin, slightly darker on the second layer's rows."""
    rows = []
    for y in range(64):
        row = bytearray([0])
        for x in range(64):
            outer = (32 <= y < 48) or (y < 16 and x >= 32) or (y >= 48 and (x < 16 or x >= 48))
            row += bytes([0, 0, 0, 0]) if outer else bytes([150, 150, 150, 255])
        rows.append(bytes(row))
    raw = b"".join(rows)

    def chunk(kind, body):
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body))

    return (b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", struct.pack(">IIBBBBB", 64, 64, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(raw))
            + chunk(b"IEND", b""))


def texture_entry(name, width, height, path=None, data=None):
    entry = {
        "name": name,
        "folder": "",
        "namespace": "",
        "id": "0",
        "width": width,
        "height": height,
        "uv_width": width,
        "uv_height": height,
        "particle": False,
        "render_mode": "default",
        "render_sides": "auto",
        "frame_time": 1,
        "frame_order_type": "loop",
        "frame_order": "",
        "frame_interpolate": False,
        "visible": True,
        "internal": path is None,
        "saved": True,
        "uuid": uid(),
    }
    if path is not None:
        entry["path"] = str(path)
        entry["source"] = png_data_url(path.read_bytes())
    else:
        entry["source"] = png_data_url(data)
    return entry


def build(set_name, skin_png):
    textures = [texture_entry("skin.png", 64, 64, data=skin_png)]
    tex_index = {}

    def tex(layer, suffix=""):
        path = EQUIPMENT / layer / f"{set_name}{suffix}.png"
        if not path.exists():
            return None
        key = (layer, suffix)
        if key not in tex_index:
            tex_index[key] = len(textures)
            textures.append(texture_entry(f"{layer}/{path.name}", 64, 32, path=path))
        return tex_index[key]

    elements, outliner = [], []

    player_children = []
    for name, frm, to, uv, outer_uv in PLAYER:
        base = cube(name, frm, to, uv, 0, 0)
        outer = cube(f"{name} Layer", frm, to, outer_uv, SECOND_LAYER.get(name, 0.25), 0)
        elements += [base, outer]
        player_children += [base["uuid"], outer["uuid"]]
    outliner.append(group("Player", player_children, locked=True))

    for piece, layer, cubes in ARMOR:
        base_tex = tex(layer)
        if base_tex is None:
            continue
        overlay_tex = tex(layer, "_overlay")
        children = []
        for part, uv, inflate, mirror in cubes:
            frm, to = PARTS[part]
            c = cube(part, frm, to, uv, inflate, base_tex, mirror)
            elements.append(c)
            children.append(c["uuid"])
            if overlay_tex is not None:
                o = cube(f"{part} Overlay", frm, to, uv, inflate + OVERLAY_GAP, overlay_tex, mirror)
                elements.append(o)
                children.append(o["uuid"])
        outliner.append(group(piece, children))

    return {
        "meta": {"format_version": "4.10", "model_format": "free", "box_uv": True},
        "name": set_name,
        "model_identifier": "",
        "visible_box": [1, 1, 0],
        "variable_placeholders": "",
        "variable_placeholder_buttons": [],
        "timeline_setups": [],
        "unhandled_root_fields": {},
        "resolution": {"width": 64, "height": 64},
        "elements": elements,
        "outliner": outliner,
        "textures": textures,
    }


def armor_sets():
    names = set()
    for layer in ("humanoid", "humanoid_leggings"):
        for png in (EQUIPMENT / layer).glob("*.png"):
            if not png.stem.endswith("_overlay"):
                names.add(png.stem)
    return sorted(names)


def main():
    global EQUIPMENT, OUT
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("sets", nargs="*", help="armor sets to build (default: all)")
    parser.add_argument("--skin", type=Path, help="64x64 player skin to wear under the armor")
    parser.add_argument("--pack", type=Path, help=f"unzipped resource pack to read (default: {PACK})")
    parser.add_argument("--out", type=Path, help=f"folder for the models (default: {OUT})")
    args = parser.parse_args()

    if args.pack:
        EQUIPMENT = args.pack.resolve() / EQUIPMENT_IN_PACK
        OUT = args.out.resolve() if args.out else args.pack.resolve() / "blockbench"
    elif args.out:
        OUT = args.out.resolve()
    if not EQUIPMENT.is_dir():
        parser.error(f"no armor textures at {EQUIPMENT}; is that an unzipped ArdanBorn pack?")

    available = armor_sets()
    wanted = args.sets or available
    unknown = [s for s in wanted if s not in available]
    if unknown:
        parser.error(f"no such armor set: {', '.join(unknown)}")

    skin = args.skin.read_bytes() if args.skin else mannequin_png()
    OUT.mkdir(parents=True, exist_ok=True)
    for name in wanted:
        target = OUT / f"{name}.bbmodel"
        target.write_text(json.dumps(build(name, skin), indent=1))
    print(f"wrote {len(wanted)} model(s) to {OUT}")


if __name__ == "__main__":
    main()
