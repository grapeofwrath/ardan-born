# Painting ArdanBorn armor in Blockbench

This kit lets you paint worn armor on a player in 3D, in [Blockbench](https://www.blockbench.net/), instead of on the flat 64x32 sheet.

## Setup

1. Unzip the ArdanBorn base pack, if you haven't already.
2. Put `armor_preview.py` in the unzipped pack folder, beside `pack.mcmeta`.
3. Run it there (you need [Python 3](https://www.python.org/downloads/), nothing else):

   ```
   python3 armor_preview.py
   ```

   On Windows, `py armor_preview.py`.

It writes one model per armor set into a new `blockbench` folder in the pack, such as `blockbench/lorien_diamond.bbmodel`.

## Painting

- Open a model with **File > Open Model** in Blockbench. You see a grey player wearing the helmet, chestplate, leggings and boots of that set.
- Paint with the brush in the **Paint** tab. Each piece is its own group in the outliner; hide one with its eye to reach what's under it.
- Save each texture you changed with **Ctrl+S** on it in the textures panel (or right-click it > **Save**). It writes straight back to the PNG in the pack, under `assets/ardanborn/textures/entity/equipment/`.
- Helmet, chestplate and boots share the `humanoid` sheet; leggings are on `humanoid_leggings`.
- Leather sets show grey: the game dyes them. Their `_overlay` texture is drawn on top undyed.

## Options

```
python3 armor_preview.py lorien_diamond         # only some sets
python3 armor_preview.py --skin myskin.png      # wear your own 64x64 skin
python3 armor_preview.py --pack path/to/pack    # read a pack somewhere else
```

Run it again after new armor sets are added to the pack. The models link to the pack by its full path, so if you move the pack folder, run it again.

The `blockbench` folder is only for painting: leave it out when you zip the pack, and send back the finished PNGs by their path.
