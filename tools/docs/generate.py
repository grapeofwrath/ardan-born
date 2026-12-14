#!/usr/bin/env python3
"""Regenerates the docs site's Ancestries, Classes, Sizes and Powers pages. See README.md next to this file.

Usage: python3 tools/docs/generate.py [output dir, default docs/content]

Sources:
  src/main/resources/heritages/*.yml   heritages (name, layer, order, icon, description, powers, max-players)
  heritage/powers/**/*.java          power titles: super("id", "Title", ...) or super(ID, "Title", ...)
  power-effects.tsv                  what each power does, plainly (id, effect); the in-game text isn't used
  power-details.md                   extra detail per power for the Powers page ("## <id>" sections)
  race-items.tsv                     each ancestry's race-item page (heritage id, page, item name)
Stops with an error if a heritage uses a power with no effect, or an ancestry has no race item,
so pages never have gaps.
"""
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
OUT = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "docs" / "content"
HERITAGES_DIR = ROOT / "src/main/resources/heritages"
POWERS_DIR = ROOT / "src/main/java/dev/grapeofwrath/ardanborn/heritage/powers"
EFFECTS_TSV = HERE / "power-effects.tsv"
DETAILS_MD = HERE / "power-details.md"
RACE_ITEMS_TSV = HERE / "race-items.tsv"

LAYERS = ["ancestry", "class", "size"]
LAYER_PAGE = {"ancestry": "Ancestries", "class": "Classes", "size": "Sizes"}
LAYER_TITLE = {"ancestry": "Ancestry", "class": "Class", "size": "Size"}

# A Java string literal; its contents are group 1.
STRING = r'"((?:[^"\\]|\\.)*)"'


def die(message):
    sys.exit(message)


def page_file(title):
    """Page file for a page title: "Ancestries" -> "ancestries.md"."""
    return title.lower() + ".md"


def anchor(text):
    """GitHub heading anchor: lowercase, drop punctuation except hyphens and spaces, spaces -> hyphens."""
    return re.sub(r"[^\w\- ]", "", text.lower()).replace(" ", "-")


def lines(path):
    """A file's lines, without line endings."""
    return path.read_text(encoding="utf-8").splitlines()


def read_race_items():
    """Each ancestry's race item: heritage id -> (page, name)."""
    items = {}
    for line in lines(RACE_ITEMS_TSV):
        if not line:
            continue
        hid, page, name = line.split("\t")[:3]
        if not (OUT / f"{page}.md").is_file():
            die(f"race-items.tsv: no page {page}.md for {hid}")
        items[hid] = (page, name)
    return items


def read_powers():
    """Powers, straight from the plugin code: one class per power. The id is a string or an ID constant in the file."""
    powers = {}
    for java in sorted(POWERS_DIR.rglob("*.java")):
        src = java.read_text(encoding="utf-8")
        const = dict(re.findall(r"static final String (\w+)\s*=\s*" + STRING + ";", src))
        for m in re.finditer(r"super\(\s*(?:" + STRING + r"|(\w+))\s*,\s*" + STRING + r"\s*,", src):
            pid = m.group(1)
            if pid is None:
                if m.group(2) not in const:
                    die(f"{java}: unknown constant {m.group(2)}")
                pid = const[m.group(2)]
            powers[pid] = {"title": re.sub(r"\\(.)", r"\1", m.group(3))}
    if not powers:
        die(f"No powers found in {POWERS_DIR}; has the BasePower constructor changed?")

    # What each power does.
    for line in lines(EFFECTS_TSV):
        if not line:
            continue
        pid, effect = line.split("\t")[:2]
        if pid not in powers:
            die(f"power-effects.tsv: unknown power {pid}")
        powers[pid]["desc"] = effect
    return powers


def read_details():
    """Extra detail for the Powers page: "## <id>" sections, each copied as Markdown."""
    details = {}
    current = None
    for line in DETAILS_MD.read_text(encoding="utf-8").splitlines(keepends=True):
        m = re.match(r"## (\S+)\s*$", line)
        if m:
            current = m.group(1)
            details[current] = ""
        elif current is not None:
            details[current] += line
    return {k: v.strip() for k, v in details.items()}


def read_heritage(path):
    """The heritage files: only the few shapes they use (key: value, a folded description, a list of powers)."""
    o = {"powers": [], "enabled": True, "max": -1, "description": ""}
    in_key = None
    for line in lines(path):
        if re.match(r"\s*#", line) or not line.strip():
            continue
        m = re.match(r"  - (\S+)", line)
        if m and in_key == "powers":
            o["powers"].append(m.group(1).removeprefix("ardanborn:"))
            continue
        m = re.match(r"  (\S.*)$", line)
        if m and in_key == "description":
            o["description"] += (" " if o["description"] else "") + m.group(1)
            continue
        m = re.match(r"([\w-]+):\s*(.*?)\s*(?:#.*)?$", line)
        if not m:
            die(f"{path}: can't read: {line}")
        key, value = m.groups()
        in_key = key
        if key == "description":
            o["description"] = "" if value.startswith(">") else value
        elif key == "powers":
            pass
        elif key == "max-players":
            o["max"] = value
        elif key == "enabled":
            o["enabled"] = value != "false"
        else:
            o[key] = value
    return o


def main():
    if not OUT.is_dir():
        die(f"Not a directory: {OUT}")
    race_item = read_race_items()
    power = read_powers()
    details = read_details()

    by_layer = {}
    used_by = {}
    for path in sorted(HERITAGES_DIR.glob("*.yml")):
        o = read_heritage(path)
        if not o["enabled"]:
            continue
        o["id"] = path.stem
        if o.get("layer", "") not in LAYER_PAGE:
            die(f"{path.name}: unknown layer {o.get('layer', '')}")
        by_layer.setdefault(o["layer"], []).append(o)
        for pid in o["powers"]:
            if not power.get(pid, {}).get("desc"):
                die(f"No effect for power {pid} (heritage {o['id']})")
            used_by.setdefault(pid, []).append(o)

    def power_link(pid):
        title = power[pid]["title"]
        return f"[{title}](powers.md#{anchor(title)})"

    for layer in LAYERS:
        heritages = sorted(by_layer.get(layer, []), key=lambda o: float(o["order"]))
        page = LAYER_PAGE[layer]
        md = [f'---\ntitle: "{page}"\n---\n']
        # A summary table of names and their powers; Sizes has none.
        if layer != "size":
            ancestry = layer == "ancestry"
            md.append(f"| {LAYER_TITLE[layer]} |{' Race item |' if ancestry else ''} Powers |\n"
                      f"|---|{'---|' if ancestry else ''}---|\n")
            for o in heritages:
                cells = [f"[{o['name']}](#{anchor(o['name'])})"]
                if ancestry:
                    if o["id"] not in race_item:
                        die(f"No race item for ancestry {o['id']} in race-items.tsv")
                    item_page, item_name = race_item[o["id"]]
                    cells.append(f"[{item_name}]({item_page}.md)")
                cells.append(", ".join(power_link(pid) for pid in o["powers"]) or "None")
                md.append(f"| {' | '.join(cells)} |\n")
        for o in heritages:
            md.append(f"\n## {o['name']}\n\n")
            md.append(f"**Icon:** `{o['icon']}` · **File:** `{o['id']}.yml`\n\n")
            if layer == "ancestry":
                if o["id"] not in race_item:
                    die(f"No race item for ancestry {o['id']} in race-items.tsv")
                item_page, item_name = race_item[o["id"]]
                md.append(f"**Race item:** [{item_name}]({item_page}.md)\n\n")
            if o["powers"]:
                md.append("| Power | What it does |\n|---|---|\n")
                for pid in o["powers"]:
                    md.append(f"| {power_link(pid)} | {power[pid]['desc']} |\n")
            else:
                md.append("No powers.\n")
        (OUT / page_file(page)).write_text("".join(md), encoding="utf-8")

    # The Powers page, by layer, each A-Z. A power belongs to the layer of the heritages that have it.
    md = ['---\ntitle: "Powers"\nentries: true\n---\n']
    count = 0
    for layer in LAYERS:
        ids = sorted((pid for pid in power if pid in used_by and used_by[pid][0]["layer"] == layer),
                     key=lambda pid: power[pid]["title"].lower())
        if not ids:
            continue
        md.append(f"## {LAYER_TITLE[layer]} powers\n\n")
        for pid in ids:
            p = power[pid]
            heritages = [f"[{o['name']}]({page_file(LAYER_PAGE[o['layer']])}#{anchor(o['name'])})"
                         for o in sorted(used_by[pid], key=lambda o: o["name"])]
            md.append(f"### {p['title']}\n\n")
            md.append(f"{p['desc']}\n\n")
            if details.get(pid):
                md.append(f"{details[pid]}\n\n")
            md.append(f"Used by {', '.join(heritages)}\n\n")
            count += 1
    (OUT / page_file("Powers")).write_text("".join(md), encoding="utf-8")
    print(f"{sum(len(v) for v in by_layer.values())} heritages, {count} powers")


if __name__ == "__main__":
    main()
