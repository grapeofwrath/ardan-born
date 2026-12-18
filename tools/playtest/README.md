# Playtest tools

A loopback-only test server and a real Minecraft client on a hidden display, so Claude can join and test the plugin. Needs Prism Launcher with a 26.3 instance (named `26.3`, or set `PRISM_BASE`) and a logged-in account that owns the game.

```
nix develop .#playtest
tools/playtest/server                      # build, start, wait until ready
tools/playtest/client                      # join as ClaudeTester
tools/playtest/rcon 'give ClaudeTester stick'
tools/playtest/input key e                 # any xdotool arguments
tools/playtest/shot /tmp/shot.png
tools/playtest/stop
```

- The server is Purpur, as the live server is (`purpurBuild` in `build.gradle.kts`; the jar is downloaded to `build/purpur/` and checked by md5). Purpur's own settings are in `run-test/purpur.yml`; after editing it, `rcon 'purpur reload'`.
- The server runs in `run-test/` (git-ignored; it holds a random RCON password) in offline mode. It listens only on 127.0.0.1. Delete `run-test/` for a fresh world.
- The client is a separate Prism instance, `ardan-test`. `run/` and your own instance are not touched.
- Aim with `rcon 'execute as ClaudeTester at @s run tp @s ~ ~ ~ <yaw> <pitch>'`; click with `input click 1` (left) or `input click 3` (right).
- Screen is 854x480, so screenshot pixels are mouse coordinates.
- First join: the resource pack is offered, then the heritage screen opens. The tests set a heritage by command first (`setup` in `playtest.py`), which closes it.
- For healing tests: `rcon 'gamerule natural_health_regeneration false'`. Escape with no menu open pauses the game, and clicks do nothing until it is closed.

## Tests

In the playtest shell, `run` starts the server and client once (or uses them if they are up), runs the scripts in
turn, and ends with one report of every script's counts, failures and time:

```
tools/playtest/run all                    # every script
tools/playtest/run quick                  # items, smithing, weapons, racemenu, heritage, enchants, artifacts, rings, apothecary, moonlit
tools/playtest/run long                   # powers, fisher, moon, adornments, circlets, armor, lore
tools/playtest/run powers rings           # named scripts
tools/playtest/run armor:edoras,mithril   # only those sections (any section whose name contains one of them)
tools/playtest/run --list armor           # a script's sections
tools/playtest/run --keep powers          # leave the server and client up afterwards
```

A single script also runs on its own, with the server and client up: `python3 tools/playtest/tests/items.py`, or
`ONLY=edoras python3 tools/playtest/tests/armor.py` for some of its sections.

| Script | Covers |
|---|---|
| `items.py` | Every item by command, every recipe, recipe and fuel guards |
| `smithing.py` | Every smithing upgrade at a real table, rune inscription, the grindstone under Purpur's `remove-attributes` |
| `armor.py` | Armor piece and full-set effects (about 20 minutes) |
| `weapons.py` | Weapon bonuses, barding, Cleave |
| `racemenu.py` | The race items menu: swap hands with a template, the recipe view lets nothing out |
| `powers.py` | Ancestry and class powers, goat-horn songs, food (about 5 minutes) |
| `heritage.py` | Heritage commands, and powers checked by attribute, damage, food and effect |
| `artifacts.py` | Artifacts used by right-click, the Arkenstone pickaxe |
| `rings.py` | Rings of Power, betrayal, the Morgul wound |
| `adornments.py` | The adornments screen, wearing, death, effects and loot (about 15 minutes) |
| `lore.py` | The 1.1 additions: new adornments, runes, provisions and relics, and the new loot places (about 20 minutes) |
| `enchants.py` | Loremaster enchantments given by component (damage, attributes, effects) and the Staff of Gandalf |
| `fisher.py` | The 1.2 additions: Teleri underwater, the Great Eagle's lift and Sky-lance, the Fisherman, the new items and the Rune of Anor (about 10 minutes) |
| `apothecary.py` | The Apothecary's Sparing Hand and Moon-brewed, Bountiful Harvest, the Bridle of Asfaloth and the Map of Moon-letters (about 5 minutes) |
| `moon.py` | The Fisherman's full-moon books, and the anvil keeping levels above the maximum (about 10 minutes) |
| `moonlit.py` | The classes under the full moon: Night-watch, Hunter's Moon, Moonlit Harvest's herbs and Wild Allies' pack (about 4 minutes) |
| `circlets.py` | The 1.5 additions: circlets and tokens, the new necklaces, backs and belts, the ring changes, buffs that stack, and the Fisherman's bait and warm seas (about 15 minutes) |

- Each script starts with `from playtest import *` (`tests/playtest.py`: RCON, the client and the checks). Two helpers differ in name from the commands they run, since `in` and `class` are Python keywords: `xdo` sends xdotool actions and `set_class` sets the class.
- Run one at a time, and leave the client alone meanwhile: they move its mouse. Each ends with the counts and a list of failures.
- `setup()` makes each script ready on its own: it respawns a tester saved dead, clears ArdanBorn cooldowns left by an earlier script, and waits until a blow lands (past join protection and the resource pack's loading).
- Cooldowns are checked and then cleared, not waited out: `cooldowns()` gives the tester's cooldowns with the seconds left (from `/ardanborn cooldowns`), and `ready()` clears them all.
- The long scripts (`armor`, `lore`, `adornments`, `circlets`) are in sections, `if section("name"):`, which `ONLY` can choose among. A section starts from the state the ones before it left, so one run alone may need a line of its own setup.
- The client's light settings (fast graphics, no clouds, minimal particles and the like) are set at every launch by `client`, which also waits for the server's resource pack to finish loading.
- They erase the tester's inventory and kill nearby mobs, and raise the tester's health to 400 so that hits can be measured.
- `/damage ... by` raises the same events as a real hit, but some damage types then have the cause `CUSTOM`. Where the cause matters, use the real thing (TNT, magma, a thrown potion).
- Chance effects are checked within 3.5 standard deviations, so a rare failure can be luck. Run it again.
- Edited heritage files in `run-test/plugins/ArdanBorn/heritages/` are never overwritten: delete the file to test the changed one from the jar.
