---
title: "Configuration"
---
## ArdanBorn settings

`plugins/ArdanBorn/config.yml` is created the first time the server starts. After you change it, run `/ardanborn reload` (or restart the server) to apply it. Horses already rolled for the Mearas and wounds already in progress keep what they have; new ones use the new settings. The heritage files in `heritages/` still need a restart. If an older file is missing a setting, the default is used.

```yaml
heritage:
  layers:
    ancestry: { enabled: true, default: none }
    class: { enabled: true, default: none }
    size: { enabled: true, default: normal_size }
  cooldown-multiplier: 1.0
  mirror-recipe: true
morgul-wound:
  enabled: true
  chance: 0.10
  servant-chance: 0.20
  min-level: 30
  stage-minutes: 3
race-items:
  power: 1.0
  overrides: {}
  disabled: []
resource-pack:
  custom-models: false
  url: ""
  sha1: ""
rings:
  shadow-rate: 1.0
rohirrim:
  damage-bonus-cap: 0.60
great-eagle:
  bearer-riders: 1
mearas:
  chance: 0.05
  foal-chance: 0.10
  shadowfax-chance: 0.20
adornments:
  drop-on-death: true
  resource-pack: true
```

### Heritage

| Name | Default | Function |
|---|---|---|
| `layers.<layer>.enabled` | `true` | Whether players have this layer (`ancestry`, `class` or `size`). A layer that is off gives no powers and isn't shown on the [heritage](heritage.md) screen |
| `layers.<layer>.default` | `none`, `none`, `normal_size` | The heritage a player has in this layer until they choose. With a default the layer never holds a player back; with `none` they must choose |
| `cooldown-multiplier` | `1.0` | Scales the cooldown of every heritage power (0.5 is half as long), from 0.1 to 10.0. Race items and armor are not changed |
| `mirror-recipe` | `true` | Whether the [Mirror of Galadriel](heritage.md#choosing-anew) can be crafted. Admins can always give it with `/heritage give-mirror` |

The heritages themselves are files in `plugins/ArdanBorn/heritages/`; see [Heritage files](installation.md#heritage-files).

### Morgul wound

| Name | Default | Function |
|---|---|---|
| `enabled` | `true` | Set to `false` to turn wounds off entirely |
| `chance` | `0.10` | Chance per melee hit from an eligible mob (0.10 is 10%) |
| `servant-chance` | `0.20` | Chance per melee hit from a Servant of the Enemy or a Ringwraith |
| `min-level` | `30` | With LevelledMobs: the lowest mob level that can wound |
| `stage-minutes` | `3` | Online minutes before the wound worsens |

**[LevelledMobs](https://modrinth.com/plugin/levelledmobs)** is optional. When it is installed, ArdanBorn reads the level it stores on each mob. If mobs on your server rarely reach level 30, as is common with weighted-random levels, lower `min-level` to suit.

### Race items

| Name | Default | Function |
|---|---|---|
| `power` | `1.0` | From 0.5 to 3.0. Scales bonus damage, damage reduction, damage dealt, healing and chances. At 2.0, +25% damage becomes +50%. |
| `overrides` | none | A power for single items effects, instead of the one above, e.g. `{sting: 1.5}` |
| `disabled` | none | Items effects that do nothing, e.g. `[sting, fellowship]` |

- A single reduction never goes above 50%, and a single chance never goes above 60%.
- Power does not change cooldowns, ranges, speed, durations, potion effects or Soft Landing.
- An id is the name of the item or effect in lower case, with underscores and no accents or apostrophes, such as `axe_of_azaghal`, `durins_wealth`. The Mithril Coat is `mithril`
- What a piece does just by being its base item (walking on powder snow, the spyglass, the turtle shell) can't be disabled.

### Rings

| Name | Default | Function |
|---|---|---|
| `shadow-rate` | `1.0` | From 0.1 to 2.0. Scales how fast [Shadow](rings-of-power.md#shadow) builds: from wearing a ring, from the Eye in the Nether, and from the greed of the Seven |

### Rohirrim

| Name | Default | Function |
|---|---|---|
| `damage-bonus-cap` | `0.60` | The most that Charge of the Mark, Spear-hardy, the [Spear of the Mark](banner-of-the-mark.md#spear-of-the-mark) and Death! can add to melee damage together (0.60 is 60%). Item power is applied before the cap |

### Great Eagle

| Name | Default | Function |
|---|---|---|
| `bearer-riders` | `1` | How many players a Great Eagle can carry at once with [Bearer](powers.md#bearer): a number, or `-1` for no limit. All of them ride on the Eagle's back |

### Mearas

| Name | Default | Function |
|---|---|---|
| `chance` | `0.05` | Chance that a wild horse of the plains, or a foal bred by one with Breeder of the Mark, is one of the Mearas (0.05 is 5%). Each horse is rolled once |
| `foal-chance` | `0.10` | Chance, for each parent that is a Meara, that a foal is one of the Mearas, whoever breeds it (so 20% when both are). Breeder of the Mark takes the better of this and `chance` |
| `shadowfax-chance` | `0.20` | Chance that a new Meara is Shadowfax, while there is none in the world |

### Adornments

| Name | Default | Function |
|---|---|---|
| `drop-on-death` | `true` | Whether worn adornments drop when a player dies, as armor does. The `keep_inventory` game rule still applies |
| `resource-pack` | `true` | Offers players the resource pack of the adornments screen as they join. Without it the screen is plain, and works the same |

### Resource pack

ArdanBorn's items are vanilla items underneath, and by default they look like them. With your own item pack they can have looks of their own, and set armor can look its own when worn. Every [release](https://github.com/grapeofwrath/ardan-born/releases) comes with a base pack to draw on, `ardanborn-base-pack-<version>.zip`, built by `tools/pack/base` in the source: every item and worn set with its own copy of the vanilla textures, under ArdanBorn's own names, so that no other pack can clash with it. Its `ITEMS.md` says which texture belongs to which item, and `/ardanborn models` lists the items it covers.

To paint worn armor on a player in 3D, in [Blockbench](https://www.blockbench.net/), take the [Blockbench kit](https://grapeofwrath.github.io/ardan-born/pack/ardanborn-blockbench-kit.zip): a script that, set beside `pack.mcmeta` in the unzipped base pack, makes a model of a player in each armor set, whose textures save straight back to the pack. Its `BLOCKBENCH.md` tells how.

| Name | Default | Function |
|---|---|---|
| `custom-models` | `false` | Draws items and worn set armor from the pack below. Every player must accept the pack, for without it the items have no texture and set armor is unseen. Items change wherever they are: in inventories and chests, in frames, on the ground, and on mobs and armor stands. They change back if this is turned off |
| `url` | `""` | Where players download the item pack. Needed when `custom-models` is on; without it the setting stays off |
| `sha1` | `""` | The pack's SHA-1, as `sha1sum` prints it. Without it the client downloads the pack again on every join |

Banners and shields are drawn by the game itself and keep their vanilla look.

The pack can be fetched from either of two places:

- **Always the newest:** `https://grapeofwrath.github.io/ardan-born/pack/ardanborn-items.zip`, with `sha1` left empty. It changes with each release, so a SHA-1 set here would soon be wrong, and players could not join.
- **One version:** the zip attached to that [release](https://github.com/grapeofwrath/ardan-born/releases), with its SHA-1 (as `sha1sum` prints it), e.g. `https://github.com/grapeofwrath/ardan-born/releases/download/v1.5.0/ardanborn-base-pack-1.5.0.zip`. Change both when you update the plugin.

```yaml
resource-pack:
  custom-models: true
  url: "https://grapeofwrath.github.io/ardan-born/pack/ardanborn-items.zip"
  sha1: ""
```

## Players

`plugins/ArdanBorn/players.yml` keeps each player's heritage and what is in their [Baggins' Pocket](powers.md#baggins-pocket). Don't edit it while the server is running.

## Shadowfax

`plugins/ArdanBorn/shadowfax.yml` records the living [Shadowfax](banner-of-the-mark.md#shadowfax). Don't edit it while the server is running. If it is deleted, another Shadowfax can appear.

## Rings of Power

`plugins/ArdanBorn/rings.yml` tracks the unique [Rings of Power](rings-of-power.md#unique-rings). Don't edit it while the server is running.

Item-clearing plugins such as ClearLag, and scheduled `/kill @e[type=item]` commands, are safe to use. If they remove a unique ring, it is put back where it was.

## Loot refills

[Rings of Power](rings-of-power.md#finding-a-ring) are found in chests, and a chest stays empty once it has been looted. If you want rings to keep appearing, turn on Paper's loot refills in `config/paper-world-defaults.yml`:

```yaml
lootables:
  auto-replenish: true
```

Looted chests then refill between `refresh-min` and `refresh-max` after being looted (12 hours to 2 days by default), and `restrict-player-reloot` stops one player farming the same chest. Refilled chests can hold rings too, and unique rings still can't be duplicated.
