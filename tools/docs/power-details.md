# Power details

Rules that don't fit in a power's one-line effect (`power-effects.tsv`). `generate.pl` prints each section under
the effect on the Powers page. Leave a power out if the effect says it all. Keep numbers in step with the code
(the power classes in `src/main/java/dev/grapeofwrath/ardanborn/heritage/powers/`).

Each section starts with `## <power key>`; everything until the next `## ` is copied as Markdown.

## bane_of_mirkwood
- The two bonuses stack: ×1.8 against a spider in woodland.

## bountiful_harvest
- Half of each drop is added, any half counted by chance: 1 wheat gives 1 or 2, 3 carrots give 4 or 5.
- Seeds and poisonous potatoes aren't raised, nor unripe crops.
- Not melons or pumpkins: a placed one can't be told from a grown one.

## bright_fish_of_the_south
- Bait works while the fish is in your off-hand as you cast. Only a moonlit book can use it up (20% chance); ordinary full-moon books, fish and everything else never do. Creative mode never uses it.
- A live catch uses the water bucket: it becomes the bucket of fish. Bait and a live catch can't happen together, since both use the off-hand.
- The meal works for any tropical fish, raw from the water or from a bucket.

## call_of_huan
- A tamed wolf, 1.5× size: 30 hearts, 4 hearts of bite damage, +20% speed, 50% knockback resistance.
- Leaves early if you log out or die. Not saved with the world.
- The cooldown starts when he leaves: when his time is up, he dies, or you log out or die. A bone while he is with you does nothing.
- Can't be fed, bred or dyed. Right-click with an empty hand to sit or stand, or sneak and right-click where he can be ridden. Drops nothing.
- Riding needs Purpur with `mobs.wolf.ridable: true` in `purpur.yml`, which lets every tamed wolf be ridden by its owner. Right-click him with an empty hand to ride; only you can ride him.
- Ridden, he bites whatever you hit or swing at within 5 blocks, at most once every 0.75 seconds. Never you or your own tamed animals.
- Bones still tame ordinary wolves. The cooldown shows on your action bar.

## deagols_luck
- Junk is rerolled anywhere you fish; the extras, treasure and Notes in a Bottle need [open water](https://minecraft.wiki/w/Fishing#Open_water), as vanilla treasure does.
- Only fish are turned into extras, full-moon books, a Note or treasure; treasure and junk stay as they are.
- Extras, one roll of 15% of fish catches, by the biome where the hook lies:

  | Biome | Extras (chance among them) |
  |---|---|
  | Rivers | clay ball 1-3 (40%), gold nugget 1-3 (30%), flint 1-2 (30%) |
  | Oceans | prismarine shard 1-2 (25%), kelp 1-3 (25%), prismarine crystals 1-2 (20%), sea pickle 1-2 (20%), sponge (8%), Heart of the Sea (2%) |
  | Swamps and mangrove swamps | slime ball 1-2 (40%), mangrove propagule (30%), glow ink sac (30%) |

- None of the extras are in vanilla's fishing loot. Other biomes have no extras.
- A [Rune of Anor](cirth-runes.md) cooks the cod and salmon, and dries the kelp.
- **Under a full moon:** fish at night in the Overworld, with nothing at all above you, and your hook in open water.
  - **Two moonlit books every full moon.** Each fish catch may be a book holding one enchantment from 1 to 5 levels above its vanilla maximum, lower levels likelier. The chance starts at 10% and rises with every fish catch that brings none (10%, 23%, 36%, 49%, 61%, 74%, 87%), so the 8th is always one; after a moonlit book it starts again at 10%. Both come within 16 fish catches at most, and on average within about 7.
  - The enchantment is drawn from 16, each as likely as any other: Protection, Fire Protection, Feather Falling, Projectile Protection, Blast Protection, Respiration, Frost Walker, Thorns, Soul Speed, Swift Sneak, Impaling, Loyalty, Riptide, Lure, Luck of the Sea and Unbreaking. The Smith forges the rest.
  - Lure and Swift Sneak stop at V. Depth Strider is never drawn, as nothing above III does more.
  - Of the other fish catches that night, 10% become the books vanilla treasure gives. Books are rolled before the extras and Notes.
  - After the second moonlit book, only ordinary books come until the next full moon. The count is kept on your character, so logging out or a restart doesn't reset it, and it is apart from the Smith's.
  - Lightning falls on your bobber when an above-max book comes up. It burns nothing and harms no one.
  - At nightfall your action bar names the moon's phase and how many nights remain until it is full; on a full-moon night it tells how many above-max books are left.
  - An anvil keeps levels above the maximum, and never costs more than 39 levels for them.

  | Rarity | Weight (chance each) | Enchantments |
  |---|---|---|
  | Common | 10 (5.9%) | Efficiency, Sharpness, Power, Quick Charge, Impaling, Density, Lunge, Lure, Protection |
  | Uncommon | 5 (3.0%) | Unbreaking, Smite, Bane of Arthropods, Knockback, Punch, Piercing, Loyalty, Breach, Luck of the Sea, Fire Protection, Feather Falling, Projectile Protection |
  | Rare | 2 (1.2%) | Fire Aspect, Sweeping Edge, Riptide, Wind Burst, Blast Protection, Respiration, Frost Walker |
  | Very rare | 1 (0.6%) | Fortune, Looting, Thorns, Soul Speed, Swift Sneak |

## delvers_instinct
- Night Vision lasts 16 seconds after you leave.

## friend_of_beasts
- Beasts: wolves, bees, polar bears, llamas, trader llamas, pandas, goats.
- Half damage covers every animal you've tamed, from any source, at any distance, while you're online. Not void or `/kill`.
- [Huan](#call-of-huan) counts.

## gift_of_men
- Sources include mobs, ore, smelting, breeding, fishing and trading.

## green_thumb
- Crops: wheat, carrots, potatoes, beetroots, nether wart, sweet berries, cocoa, torchflowers, melon and pumpkin stems. Not pitcher plants.
- Wheat takes about 2-3 minutes from seed to ripe.

## hands_of_the_healer
- The herbs must be in your main hand. The two cooldowns are separate and show on your action bar. A herb is used only when a heal happens, not while a cooldown is running.
- Holding back a Morgul wound restarts its timer; it doesn't cure it. Once every 10 minutes per wounded player, by any Cleric.
- Sneak and right-click works at anything, and doesn't cure Poison or Wither.
- [Healer of Imladris](#healer-of-imladris) raises the heal to 4.5 hearts for a Peredhil.
- Healing a Great Eagle doesn't climb onto its back.
- Unsneaked right-click at the air or a block heals you 1 heart, as it does for anyone.

## healer_of_imladris
- Any source: beacons, [Star of Eärendil](#star-of-eärendil), [Hands of the Healer](#hands-of-the-healer).
- Not natural regeneration from hunger.

## hunt_prey
- A hit on another mob moves the mark.
- The marking arrow gets no bonus unless that mob was already marked.
- Never marks players.

## leaf_walker
- Any leaves, including azalea and mangrove. You can't pass through them.

## sparing_hand
- A stand belongs to whoever last closed it with an ingredient in it. Loading by hopper doesn't change that, so a hopper-fed stand you set going keeps the bonus.
- You must be online when the brew finishes.
- The ingredient is put back only if its slot is empty or holds the same item.

## foreknowledge
- The hint is what the table shows when you hover over an offer. The cost and the lapis are unchanged.
- Taking the item out and putting it back shows the same offers, as in vanilla. Enchanting anything gives new ones.
- A book keeps one enchantment fewer than the offer would give an item, as in vanilla.

## scholars_anvil
- "Under a full moon" is the Smith's rule: night of a full moon in the Overworld, with nothing at all between you and the sky.
- Sharpness V and Sharpness V make Sharpness VI; VI and VI make VII, and so on up to X. Both must hold the same level: Sharpness VI and Sharpness V keep VI. It works for items and books alike, and for the [Loremaster enchantments](loremaster-enchantments.md).
- Enchantments with only one level (Mending, Silk Touch, the curses) can't rise. Quick Charge, Lure and Swift Sneak stop at V, and Depth Strider at III, since more would break the item or do nothing.
- A merge that raises a level costs at most 39 levels, so it is never too expensive. Otherwise the anvil works for you as for anyone else.
- Purpur's `allow-higher-enchants-levels` can stay off; then only a Loremaster can raise levels above the maximum this way.

## moonbound
- The sky needn't be visible.
- At nightfall your action bar names the moon's phase and how many nights remain until it is full. Anyone can learn the same at any hour by looking at a clock in an item frame.

## smiths_mark
- **Under a full moon:** craft at night in the Overworld, with nothing at all overhead.
  - Tools and weapons are pickaxes, axes, shovels, hoes, swords, spears, maces, bows and crossbows. Armor isn't blessed; armor, the trident and the fishing rod are the Fisherman's.
  - The enchantment is drawn from those of these 18 that fit the item, each as likely as any other: Efficiency, Fortune, Unbreaking, Sharpness, Smite, Bane of Arthropods, Knockback, Fire Aspect, Sweeping Edge, Looting, Lunge, Density, Breach, Wind Burst, Power, Punch, Quick Charge and Piercing. A pickaxe, for one, is Efficiency, Fortune or Unbreaking, a third each.
  - Every moonlit enchantment starts one level above its vanilla maximum and goes up to **5 levels above it**: Sharpness VI-X, Fortune IV-VIII, Unbreaking IV-VIII, Knockback III-VII, Fire Aspect III-VII. Lower levels are likelier; for Fortune, IV is 5 times as likely as VIII.
  - Quick Charge stops at V.
  - The result slot shows the item glinting, but hides its enchantments until you take it. Taking the ingredients out and putting them back gives the same roll. Each item you take rolls a new one.
  - **Twice per full moon.** Each moonlit item you take counts, and your action bar shows how many are left. The count is tracked on your character, so logging out or a restart doesn't reset it, and it starts over at the next full moon. After the second, crafting is ordinary until then.
  - Moonlit items must be taken one click at a time; shift-click is refused for them.
  - Taking a moonlit item calls lightning down onto the crafting table, or onto you if you crafted in your own grid, once for each moonlit enchantment it received.
  - At nightfall your action bar names the moon's phase and how many nights remain until it is full; on a full-moon night it tells how many moonlit items are left. Anyone can learn the phase at any hour by looking at a clock in an item frame.
  - Crafter blocks never bless an item.
  - An anvil keeps moonlit levels, also when merging with a book or item of the same enchantment, and never costs more than 39 levels for them.

**How many enchantments**

| Enchantments | Chance |
|---|---|
| 1 | 89% |
| 2 | 10% |
| 3 | 1% |

Each extra one is drawn from what's left, skipping any that clash with what the item already has (Sharpness, Smite and Bane of Arthropods exclude each other, as do Riptide and Loyalty, and Density and Breach).

**Which enchantment**

| Rarity | Weight | Enchantments |
|---|---|---|
| Common | 10 | Efficiency, Sharpness, Power, Quick Charge, Impaling, Density, Lunge, Lure |
| Uncommon | 5 | Unbreaking, Smite, Bane of Arthropods, Knockback, Punch, Piercing, Loyalty, Breach, Luck of the Sea |
| Rare | 2 | Fire Aspect, Sweeping Edge, Riptide, Wind Burst |
| Very rare | 1 | Fortune, Looting |

Never drawn: Silk Touch, Mending, Infinity, Flame, Multishot, Channeling. Only those that fit the item count, so the odds depend on the item. For a diamond pickaxe the choices are Efficiency (10), Unbreaking (5) and Fortune (1): 63% Efficiency, 31% Unbreaking, 6% Fortune.

## sky_lance
- Any spear works, of any material, in the main hand.
- The hand swap doesn't happen while you push. On the ground, or without a spear, the key swaps hands as normal.
- Right-click charges the spear as normal, and costs no hunger.
- A push can't bring you past 2 blocks per tick.

## tough_as_old_tree_roots
- Slowness from other ArdanBorn powers isn't shortened.

## unseen
- Speed I lasts while you sneak, and a moment after.
- A mob you hit can fight back, and one already chasing you may keep chasing.
- The cloak alone hides you beyond 8 blocks; with this power, beyond 6.

## woodland_stride
- Woodland: any biome with *forest*, *taiga*, *jungle*, *grove* or *woods* in its name.

## feast_of_starlight
- Any food or drink that fills hunger counts. Glass overhead counts as open sky; leaves don't, as for [Star of Eärendil](#star-of-eärendil).
- Saturation never rises above your hunger level, as in vanilla.
- Regeneration I is given to every player within 8 blocks, Silvan or not. A stronger Regeneration they already have is kept.

## elvenkings_arrows
- Only arrows that could be picked up come back: never those from Infinity, a Ranger's [Endless Quiver](#endless-quiver) or a crossbow's extra Multishot arrows.
- Players and armor stands don't count as mobs.
- An arrow that comes back can't also be picked up where it lands. A Piercing arrow comes back at most once.
- If your inventory is full, it drops at your feet.

## wrath_of_the_noldor
- Creatures of the Nether: blazes, ghasts, magma cubes, hoglins, piglins, piglin brutes.

## charge_of_the_mark
- Riding means a horse, donkey, mule, camel or llama. Galloping is 4 blocks per second or more.
- A hit that knocks a monster back starts the 3 seconds again. Bosses aren't knocked back.
- Adds to Spear-hardy, the [Spear of the Mark](banner-of-the-mark.md#spear-of-the-mark) and Death!, up to [60%](configuration.md#rohirrim) together.

## breeder_of_the_mark
- Each quality is the better of the foal's own and its parents' average.
- Works on mules, but only horses can be Mearas.

## spear_hardy
- Adds to [Charge of the Mark](#charge-of-the-mark) and the Rohirrim's items, up to [60%](configuration.md#rohirrim) together.

## bane_of_the_dunlendings
- Illagers: pillagers, vindicators, evokers and illusioners. Not ravagers, vexes or witches.
- Not part of the 60% cap; multiplies with it.

## moon_brewed
- The stand is yours as for [Sparing Hand](#sparing-hand): you last loaded it by hand, and you are online when the brew finishes.
- Full moon: the first night of the 8-night cycle, from time 13000 to 23000. The moon clock and the Beornings' nightfall message tell the phase.
- Open sky: no block above the stand.
- Strongest means within the potion's own kind: Strength becomes III, Swiftness III, Healing III, Slowness V. Resistance stops at IV, as the strong Turtle Master gives. A potion of one level (Fire Resistance, Night Vision, Invisibility, Water Breathing, Slow Falling) lasts twice as long.
- It works on splash and lingering potions too. The potion keeps its name and is marked *Moon-brewed*.
- [Potion Master](#potion-master) raises it one level more when you drink or throw it.

## wild_allies
- Only melee hits on hostile mobs. Never players, and never tamed animals, yours or another's.
- Beasts already near keep at the foe for 20 seconds, or until it falls, then return to their own ways.
- The beast called: a fox in taiga, a polar bear in snowy and frozen biomes, an ocelot in jungles, and a wolf anywhere else. It comes about 3 blocks away.
- It is called only when no wild wolf, fox or polar bear is near. It drops nothing and isn't saved with the world.
- The 2-minute cooldown starts when it comes.
- Full moon: from time 13000 to 23000 on the first night of the 8-night cycle, anywhere in the Overworld; open sky isn't needed. The beasts already near still fight for 20 seconds.

## unyielding
- Only melee blows, not arrows or blasts. The damage returned is thorns damage from you, so melee bonuses don't add to it.
- Axes can't disable your shield, whether a player's or a vindicator's.

## moonlit_harvest
- Full moon: from time 13000 to 23000 on the first night of the 8-night cycle, anywhere in the Overworld; open sky isn't needed.
- Herbs: from short and tall grass, ferns, large ferns and every flower, broken by hand or tool, but not in creative.

## hunters_moon
- Full moon: as for [Moonlit Harvest](#moonlit-harvest).
- The faster arrows go from bows and crossbows, and fly farther too.

## night_watch
- Full moon: as for [Moonlit Harvest](#moonlit-harvest).
- [Unyielding](#unyielding) and [Hardened Veteran](#hardened-veteran) are not changed.
