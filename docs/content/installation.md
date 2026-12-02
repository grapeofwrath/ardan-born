---
title: "Installation"
---
Requires **Paper 26.3**. No other plugin is needed.

## Steps

1. Put `ArdanBorn-*.jar` in `plugins/` and start the server.
2. Optional: change the [settings](configuration.md).

[LevelledMobs](https://modrinth.com/plugin/levelledmobs) is optional. With it, mob levels decide which undead can inflict a [Morgul wound](configuration.md#morgul-wound).

## Heritage files

Each ancestry, class and size is a file in `plugins/ArdanBorn/heritages/`, e.g. `dwarf.yml`:

```yaml
name: Dwarf
layer: ancestry
order: 7
icon: iron_pickaxe
description: >-
  Aulë made the Dwarves to endure, ...
powers:
  - axe_of_durin
  - delvers_instinct
  - forge_hardened
  - mahals_gift
# max-players: 5   # at most this many players at once; leave out for any number
# enabled: false    # hides this heritage
```

| Key | Meaning |
|---|---|
| `name`, `description` | What players see |
| `layer` | `ancestry`, `class` or `size` |
| `order` | Place in the list, lowest first |
| `icon` | An item id, shown on the heritage's page |
| `powers` | Power ids from the [Powers](powers.md) page |
| `max-players` | Optional: how many players may have it at once |
| `enabled` | Optional: `false` hides it. Players who had it choose that layer again |

- ArdanBorn writes these files on the first start. You may edit any of them; an update never overwrites a file you have edited, but an unedited one is updated with the new version.
- A deleted file comes back on the next start. To remove a heritage, set `enabled: false` instead.
- A new file of your own becomes a new heritage. Restart the server after changing these files.

## Namespace

`ardanborn`, for item data, recipe keys and the plugin's player data.
