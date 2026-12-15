"""Minimal reader for .mca region files: yields block entities with a LootTable (chests, barrels) and vaults."""
import gzip
import struct
import zlib
from pathlib import Path


def _nbt(buf, pos, tag):
    if tag == 1: return struct.unpack_from(">b", buf, pos)[0], pos + 1
    if tag == 2: return struct.unpack_from(">h", buf, pos)[0], pos + 2
    if tag == 3: return struct.unpack_from(">i", buf, pos)[0], pos + 4
    if tag == 4: return struct.unpack_from(">q", buf, pos)[0], pos + 8
    if tag == 5: return struct.unpack_from(">f", buf, pos)[0], pos + 4
    if tag == 6: return struct.unpack_from(">d", buf, pos)[0], pos + 8
    if tag == 7:
        n = struct.unpack_from(">i", buf, pos)[0]; pos += 4
        return buf[pos:pos + n], pos + n
    if tag == 8:
        n = struct.unpack_from(">H", buf, pos)[0]; pos += 2
        return buf[pos:pos + n].decode("utf-8", "replace"), pos + n
    if tag == 9:
        t = buf[pos]; n = struct.unpack_from(">i", buf, pos + 1)[0]; pos += 5
        out = []
        for _ in range(n):
            v, pos = _nbt(buf, pos, t); out.append(v)
        return out, pos
    if tag == 10:
        out = {}
        while True:
            t = buf[pos]; pos += 1
            if t == 0: return out, pos
            n = struct.unpack_from(">H", buf, pos)[0]; pos += 2
            name = buf[pos:pos + n].decode("utf-8", "replace"); pos += n
            out[name], pos = _nbt(buf, pos, t)
    if tag == 11:
        n = struct.unpack_from(">i", buf, pos)[0]; pos += 4
        return list(struct.unpack_from(f">{n}i", buf, pos)), pos + 4 * n
    if tag == 12:
        n = struct.unpack_from(">i", buf, pos)[0]; pos += 4
        return None, pos + 8 * n
    raise ValueError(tag)


def chunks(path):
    data = Path(path).read_bytes()
    for i in range(1024):
        off = int.from_bytes(data[i * 4:i * 4 + 3], "big")
        if not off: continue
        start = off * 4096
        length = struct.unpack_from(">i", data, start)[0]
        kind = data[start + 4]
        raw = data[start + 5:start + 4 + length]
        if kind == 1: raw = gzip.decompress(raw)
        elif kind == 2: raw = zlib.decompress(raw)
        elif kind != 3: raise ValueError(f"compression {kind}")
        root, _ = _nbt(raw, 3 + struct.unpack_from(">H", raw, 1)[0], 10)
        yield root


def loot_blocks(region_dir):
    """(id, x, y, z, loot table or vault config) for every block entity with a loot table, and every vault."""
    for f in Path(region_dir).glob("*.mca"):
        for c in chunks(f):
            for be in c.get("block_entities", []):
                if "LootTable" in be:
                    yield be["id"], be["x"], be["y"], be["z"], be["LootTable"]
                elif be.get("id") == "minecraft:vault":
                    cfg = be.get("config", {})
                    yield be["id"], be["x"], be["y"], be["z"], cfg.get("loot_table", "minecraft:chests/trial_chambers/reward")
