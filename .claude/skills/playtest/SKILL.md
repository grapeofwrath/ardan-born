---
name: playtest
description: Run, write and debug ArdanBorn's in-game playtests (tools/playtest: its scripts, groups, sections, helpers and known flaky checks), and the docs checks that go with a release. Use with the global minecraft-playtest skill, which covers the harness and Minecraft testing pitfalls in general.
---

# ArdanBorn playtests

Load the global **minecraft-playtest** skill first: it covers the harness, the runner, writing checks and the
Minecraft pitfalls. This one adds what is ArdanBorn's own. `tools/playtest/README.md` has the table of scripts.

## Running

```
nix develop .#playtest -c tools/playtest/run quick          # ~20 min: items smithing weapons heritage enchants artifacts rings apothecary moonlit
nix develop .#playtest -c tools/playtest/run long           # powers fisher moon adornments circlets armor lore
nix develop .#playtest -c tools/playtest/run armor:edoras   # one section
tools/playtest/run --list armor lore adornments circlets    # the sectioned scripts
```

Ports 25566 / RCON 25576, display `:99`, Prism instance `ardan-test`; StonksMC's harness can run beside it.

## What setup() does here

On top of the generic steps (respawn, test ground, 400 health, wait until a blow lands): Dúnedain ancestry and the
Cleric class (a class with no combat effects), armor ignored (`t:z` modifier), knockback resistance 1, plains
biome on the test ground, and `/ardanborn cooldowns <tester> clear` so no cooldown carries over from an earlier
script.

## ArdanBorn helpers

`heritage(id)` (an ancestry; `"human"` is none) and `set_class(id)`; `wear("set")`, `wear("set:netherite",
"head")`, `wear()` to strip; `hold("our_item")` gives by id, `hold("minecraft:...")` by components; `pdc(key)` reads
an `ardanborn:` key on the tester; `arrow(n)`; `massrate` and `hrate` for chance effects on many mobs or hits;
`cooldowns()` (`{name: seconds}`: a power's title, or a plain `Cooldown`'s class, e.g. `"OreSenseEffect"`,
`"GoatHornSongs"`) and `ready()` to clear them; `section(name)`.

## Things that are ArdanBorn's

- **Cooldowns:** `/ardanborn cooldowns <player> [clear]` (permission `ardanborn.cooldowns`) covers every
  `heritage.Cooldown`. A new cooldown that doesn't use that class can't be cleared: use the class.
- **Heritage files:** an edited file in `run-test/plugins/ArdanBorn/heritages/` is never replaced; delete it to test
  the jar's. One no longer bundled is removed on start ("Removed N heritage file(s)").
- **New powers** need the class in `heritage/HeritagePowers.java`, the id in the heritage yml, a row in
  `tools/docs/power-effects.tsv` (the docs generator stops without it), and a check in a script.
- **Full moon:** `Powers.isFullMoonNight` = night and phase 0, any sky. `moonlit.py` and `moon.py` set it with
  `time set 18000` (and `advance_time false`).
- **Brewing:** a stand's brewer is `PublicBukkitValues:{"ardanborn:brewer":"<uuid string>"}` (`apothecary.py` has the
  UUID conversion).
- **Healing Herbs** and Athelas are both prismarine crystals: count them by name.
- **Effects outliving a cooldown:** the Orc-draught's swifter blows last 10 s after `ready()`.
- **Unreleased adornment pack:** serve it with `hugo server` and point `-Dardanborn.pack-url` at it.

## Known flaky checks

`heritage.py` "and it drops cobblestone"; `enchants.py` the skeleton 14 blocks off and "Bounding: Jump Boost while
sprinting". Rerun the section before digging in. Past session reports: `tools/playtest/latest-log.md`.

## Docs checks with a release

- After editing `tools/docs/*`, run `python3 tools/docs/generate.py` and commit the generated pages; the Docs
  workflow fails if they're out of date (it happened when a detail was edited after generating).
- Build: `nix develop -c hugo --source docs --destination <scratch> --panicOnWarning`.
- After a deploy, check the live stylesheet in each encoding (`curl -s -o /dev/null -w '%{size_download}' -H
  "Accept-Encoding: identity"`, then `br`, then `gzip`). Once GitHub Pages served it empty to non-gzip requests and
  the site had no styles; rerunning the Docs workflow fixed it.
