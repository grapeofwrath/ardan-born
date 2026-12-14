---
title: "Rings of Power"
---
Great was the strength of the Rings of Power, and anyone might take it up. But upon every one of them lay a curse; and in those who wear them the [Shadow](#shadow) grows.

## Finding a ring

The rings cannot be crafted. They lie hidden in the chests of ancient cities, of strongholds and of bastion remnants, in the treasure of end cities, in woodland mansions and in the ominous vaults of trial chambers, for those who have the fortune to find them. Rings of the Seven lie also in the delvings of mineshafts, for they were given to the Dwarf-lords; and Rings of the Nine in the fortresses of the Nether, for their bearers serve the Enemy. And as Déagol found the One in the waters of Anduin, so a ring may come up on a fishing line cast into a river.

| Where | Ring | Chance |
|---|---|---|
| Chests of ancient cities, strongholds, bastion remnants and woodland mansions, the treasure of end cities, and ominous vaults of trial chambers | Ring of the Seven, Ring of the Nine | 10% each |
| The same places | Narya, Nenya, Vilya, the One Ring | 5% each, and only while that ring is not already in the world ([unique](#unique-rings)) |
| Chests of mineshafts | Ring of the Seven | 2% |
| Chests of nether fortresses | Ring of the Nine | 2% |
| A catch from open water in a river | Any ring | 1%; a unique ring only while it is not already in the world |

## Wearing a ring

Take the ring in your off-hand and right-click to put it on, and right-click again to take it off; in the main hand it does nothing. If it is moved from your off-hand it is taken off, and no one can wear two at once.

## The rings

| Ring | Power while worn | Shadow each second |
|---|---|---|
| **Ring of the Seven** | Ores yield as though your tool has 2 more levels of Fortune, and at times 1-3 gold nuggets besides. With each ore mined greed adds 0.8 Shadow. | 0.2 |
| **Ring of the Nine** | **Deathless:** a lethal hit leaves you with 1 heart, at the price of 40 Shadow. **Wraith-world:** monsters more than 8 blocks away do not perceive you. | 0.55 |
| **Narya**, the Ring of Fire | You have Fire Resistance, and powder snow does not freeze you; your melee hits set your foes alight; blazes and magma cubes do not attack you unless you strike them first; and you and all players within 8 blocks have Strength I. | 0.1 |
| **Nenya**, the Ring of Adamant | You have Water Breathing, Dolphin's Grace and Resistance I, and your gear loses no durability. Crops within 16 blocks of you have a 50% chance to grow a second stage each time they grow, and saplings within 16 blocks grow twice as fast. | 0.1 |
| **Vilya**, the Ring of Air | You have Speed I and Jump Boost I; every 5 seconds you and all players within 8 blocks are healed of 1 heart of harm; and a firework that drives your elytra flies twice as long. | 0.1 |
| **The One Ring** | You have Strength II, Resistance I, Regeneration I and Night Vision, and you are invisible; monsters more than 6 blocks away do not perceive you, though you wear armor; you are Deathless, at the lesser price of 10 Shadow; and every 10 seconds one monster within 12 blocks of you is turned upon the monster nearest it, and lets players be for 10 seconds. | 0.75 |

Ores taken with Silk Touch are not multiplied. Invisibility is given by the One Ring alone; other things that hide you, as the Ranger's craft or an [Elven Cloak](adornments.md#the-adornments), only shorten the distance at which monsters perceive you, and the rings' own distance is not shortened by them. Deathless is of no avail against the void or `/kill`. And though monsters may not perceive you, one that you have struck can still strike back.

### Buffs that stack

When two things give you the same buff at once, as the Strength of Narya and that of the [Horn of Gondor](star-of-elendil.md#horn-of-gondor) or the [Horn of Boromir](adornments.md#the-adornments), it is one level higher while both last; but stacking never raises a buff above II. This holds for the rings, the horns and the adornments, and not for potions.

## Shadow

Shadow is numbered from 0 to 100, and it is not lost by logging out. While any lies upon you, a bar at the top of the screen shows how far it has grown, and names its stage. The rates given here are those of the default [setting](configuration.md#rings), which may make them swifter or slower.

| Cause | Change |
|---|---|
| While a ring is on | It rises at the rate of that ring. |
| While no ring is on | It falls by 1 every 10 seconds, so that from 100 to 0 is about 17 minutes. |
| [Miruvor](provisions-and-craft.md#miruvor) | It falls by 15. |
| [Longbottom Pipe](mathom.md#longbottom-pipe) | It falls by 5. |

| Shadow | Stage | What befalls |
|---|---|---|
| Below 25 | Faint | Nothing yet. |
| 25 and above | Rising | Whispers come to your ear. |
| 50 and above | Heavy | Hunger comes upon you, and now and then Darkness. |
| 75 and above | Consuming | You suffer Wither I while the ring is on; and if you take damage with the ring in your off-hand, there is a 20% chance that it puts itself on. |
| 100 | | The ring [betrays](#betrayal) you. |

### Betrayal

When the Shadow is full the ring forsakes its bearer. It drops from your hand, and may be found as far as 16 blocks away; Wither II is upon you for 10 seconds, and your Shadow falls to 50. Then two **Servants of the Enemy** come, in the form of wither skeletons. But if it was the One Ring that betrayed you, three **Ringwraiths** come in their stead, wither skeletons clad in black and riding skeleton horses.

For 2 minutes they hunt you, and then they vanish, and they leave nothing behind when slain. One in five of their melee hits leaves a [Morgul wound](morgul-wound.md). But in the Nether the One Ring keeps to your hand; see [below](#the-one-ring-in-the-nether).

## Those who hunt the rings

### The new moon

On nights of the new moon the Black Riders are abroad in the Overworld, and they seek those who carry Narya, Nenya, Vilya or the One Ring anywhere in their inventory. The Seven and the Nine do not draw them.

| | If the ring is carried | If the ring is worn |
|---|---|---|
| Chance each minute | 3% | 10% |
| Chance over a whole night | About 1 in 4 | About 2 in 3 |

- They come no more than once in each new moon: 3 Ringwraiths, or 5 for the One Ring.
- They appear 32-48 blocks away and out of sight, and ride toward you; and when they are within 16 blocks they attack. Your action bar gives warning: *The Black Riders are abroad…*
- They depart at dawn, or after 5 minutes. If you carry the ring no longer, they lose your trail after 30 seconds.
- From them the wraith-world does not hide you. They leave nothing behind when slain, and one in five of their melee hits leaves a [Morgul wound](morgul-wound.md).

### The One Ring in the Nether

When the One Ring is carried into the Nether by a finger or a pocket, the Eye is drawn to it along with all his might:

- You have Slowness II for as long as you remain there with the ring.
- Shadow rises by 0.4 each second, and by the ring's own rate besides if it is worn. The wraith-world does not hide you.
- While the ring is on, it will not leave your hand: it cannot be dropped, swapped or moved from your off-hand. Each attempt to take it off succeeds at a chance of 100 less your Shadow, in percent, but never less than 10%; and each other player within 8 blocks adds 5% more, up to 15%. After a failed attempt you must wait a second.
- When it is off, to drop it or lay it in a container needs the same chance, and so does casting it into lava, though you look upon the fire as you cast it.
- At 100 Shadow the ring does not leave you. It puts itself upon your hand, and the rest of [betrayal](#betrayal) comes upon you.
- Every 5 seconds the hostile creatures within 24 blocks turn upon you: piglins and brutes, whether you wear gold or no, ghasts, blazes, wither skeletons, hoglins and magma cubes. Zombified piglins do not heed it.
- Every 3 minutes there is a 30% chance that 2 Ringwraiths are sent, from 24-32 blocks away. They hunt as on the new moon, and turn back if you leave the Nether or lose the ring.

Only in [Mount Doom](#mount-doom) may this be stopped.

## Unique rings

Of Narya, Nenya, Vilya and the One Ring there is but one each in the world. When one is dropped it does not despawn, and nothing can destroy it save Mount Doom; and if `/kill` or a plugin should remove it, it is set again where it lay.

A unique ring is lost when its item falls into the void, or when no player has carried it for 7 days; and then it may be found anew. Once that has happened, any older copy crumbles when someone picks it up, opens the chest where it lies, or logs in carrying it: *The ring is gone, as a shadow in the dusk…*

### Mount Doom

If the One Ring is cast into lava in the Nether, it is unmade. Then the Shadow of every player online falls to 0, and the whole server is told of it; and to the one who cast it in are given 30 levels' worth of experience. Thereafter the One Ring may be found again. But if the ring should fall into the fire with no hand to cast it, as from one who dies there, then it is either lost, or unmade without reward, and the Shadow does not pass.

Fire alone cannot unmake it, and neither fire nor lava can unmake Narya, Nenya or Vilya.

## For server owners

- [Ring tracking, item-clearing plugins and loot refills](configuration.md#rings-of-power)
- [`/ardanborn give`](commands.md#ardanborn-give) can give any ring, and a unique ring so given becomes the current one.
- [`/ardanborn ring release`](commands.md#ardanborn-ring-release) returns a unique ring to the loot pool when it lies where none can reach it.

`custom_model_data`: `ring_<ring>`, e.g. `ring_one`, `ring_narya`
