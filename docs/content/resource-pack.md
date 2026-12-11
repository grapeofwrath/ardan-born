---
title: "Resource pack"
---
ArdanBorn's items are vanilla items underneath, and by default they look like them. With your own item pack they can have looks of their own, and set armor can look its own when worn.

## The base pack

Every [release](https://github.com/grapeofwrath/ardan-born/releases) comes with the base pack, `ardanborn-base-pack-<version>.zip`, built by `tools/pack/base` in the source: every item and worn set with textures of its own, under ArdanBorn's own names, so that no other pack can clash with it. Use it as it is, or paint over it. An item added in a later version starts with a copy of its vanilla texture until it is painted. Its `ITEMS.md` says which texture belongs to which item, and `/ardanborn models` lists the items it covers.

All of ArdanBorn's custom textures are human-made.

Banners and shields are drawn by the game itself and keep their vanilla look.

## Painting armor in Blockbench

Worn armor is drawn on a flat sheet, which is hard to read. The [Blockbench kit](https://grapeofwrath.github.io/ardan-born/pack/ardanborn-blockbench-kit.zip) lets you paint it on a player in 3D, in [Blockbench](https://www.blockbench.net/), instead.

1. Unzip the base pack, and put the kit's `armor_preview.py` beside its `pack.mcmeta`.
2. Run `python3 armor_preview.py` there (`py armor_preview.py` on Windows). It needs only [Python 3](https://www.python.org/downloads/), and writes one model per armor set into a new `blockbench` folder in the pack.
3. Open a model in Blockbench with **File > Open Model**: a grey player wearing the helmet, chestplate, leggings and boots of that set.
4. Paint in the **Paint** tab, and save each texture you change (**Ctrl+S** on it in the textures panel). It is written straight back to its PNG in the pack.

Helmet, chestplate and boots share the `humanoid` sheet; leggings are on `humanoid_leggings`. Leather sets show grey, for the game dyes them, and their `_overlay` is drawn over them undyed. Run the script again when new sets are added, or if the pack is moved. Leave the `blockbench` folder out when you zip the pack. The kit's `BLOCKBENCH.md` tells the rest.

## On a server

The server draws items from the pack only when its [resource pack settings](configuration.md#resource-pack) say so, and players download the pack from the link given there.
