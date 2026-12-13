---
title: "Loremaster Enchantments"
---
Much was known to the wise of old that the makers of later days forgot, and the [Loremasters](classes.md#loremaster) kept it. These enchantments come only from a Loremaster's enchanting table ([Lore of the Wise](powers.md#lore-of-the-wise)); no other table gives them, nor any trader, chest or fishing line. Yet once they are set upon an item they serve whoever bears it, and they pass through anvils, books and grindstones as any other enchantment does.

## How they are given

At a Loremaster's table they join the enchantments the table may roll, by the same rules and with weights as vanilla's are, and they are likelier in the dearer offers, for none needs fewer than 10 levels of power. With [Foreknowledge](powers.md#foreknowledge) the Loremaster sees every enchantment of each offer before choosing.

Each effect grows with the level by a fixed amount, up to the cap in the table. A level above the maximum, as a Loremaster may raise at the anvil under the full moon ([Scholar's Anvil](powers.md#scholars-anvil)), goes on growing until it meets the cap.

## Melee weapons

On swords, axes, maces and spears; Waylay on swords alone.

| Enchantment | Max | Each level | Cap |
|---|---|---|---|
| Thirst | III | Your melee hits heal you for 4% of the damage dealt | 40% |
| Fell Blow | III | Strike the same foe again within 3 seconds and the blow deals 4% more for each hit before it in the chain, up to 3 | 60% more |
| Giant-slayer | V | 5% more damage to a foe with more maximum health than you | 75% more |
| Tripping | III | 8% chance that the foe is stopped where it stands for 1 second, unable to walk or jump | 50% |
| Plunder | III | 25% more experience from what you slay | 200% more |
| Waylay | V | Your hits from behind deal 7% more, and 14% more to a foe that isn't targeting you | 50% more, or 100% more to a foe unaware |

## Bows and crossbows

| Enchantment | Max | Each level | Cap |
|---|---|---|---|
| Far-flight | III | Arrows fly 15% faster, and so farther and flatter, dealing the same damage | 75% faster |
| Splintering | III | When the arrow strikes a creature, 1 more hostile creature within 4 blocks takes a third of the damage | 6 creatures |
| Pinning | III | The creature struck is held in place for 0.5 seconds, though it may still strike | 3 seconds |
| Ricochet | III | An arrow that strikes a block at 60° or less bounces off once more instead of sticking, keeping three quarters of its speed | 5 bounces |
| Steady Hand | III | Bows only: an arrow loosed before full draw flies as though drawn 20% further, and at full draw it is critical | full draw |

## Tridents

On tridents, and so on the Spear of the Havens. All but Pearl-diver work when the trident is thrown.

| Enchantment | Max | Each level | Cap |
|---|---|---|---|
| Harpoon | II | A creature the trident strikes is dragged 3 blocks toward you, though never onto you; bosses are not moved | 8 blocks |
| Skewer | IV | The trident passes through 1 creature, striking it, before it stops; none is struck twice | 6 creatures |
| Deep-drag | III | The creature struck has Slowness II and can neither jump nor rise in water, for 1 second | 5 seconds |
| Pearl-diver | III | Creatures of the sea slain with the trident, thrown or swung, have a 10% chance to drop a prismarine shard or crystal, and 1% to drop a nautilus shell | 50%, 5% |
| Tidegate | III | Sneak as you throw, and where the trident strikes you are carried to it, unharmed; once in 20 seconds, 4 fewer for each level | once in 8 seconds |

## Tools

On pickaxes, axes, shovels and hoes, save where told.

| Enchantment | Max | Each level | Cap |
|---|---|---|---|
| Deepdelver | III | Below Y 0 you mine 10% faster | 50% faster |
| Lore-gathering | III | Ores give 25% more experience, and logs and stone have a 2% chance to give 1 | 200% more, 15% chance |
| Ready Hand | I | What you break goes straight into your inventory, and only what does not fit falls to the ground | |
| Gravel-ward | I | Pickaxes and shovels: sand, gravel and the like that would fall when you break the block beneath them are broken at once | |
| Collier | III | Axes: each log has a 10% chance to give a piece of charcoal as well | 100% |

## Armor

| Enchantment | On | Max | Each level | Cap |
|---|---|---|---|---|
| Watchful | Helmet | II | When a hostile creature within 8 blocks begins to hunt you, you hear a chime from where it stands | 32 blocks |
| Iron Will | Helmet | III | Harmful effects on you last 10% less | 60% less |
| Unnoticed | Helmet | III | Hostile creatures notice you only within 10% less than their usual range | 50% less |
| Reflex | Chestplate | III | 10% chance to catch an arrow that would strike you: it does no harm and goes into your inventory | 50% |
| Riposte | Chestplate | III | After a melee blow strikes you, your next melee hit within 2 seconds deals 10% more | 60% more |
| Lifebond | Chestplate | III | All healing you receive is 8% greater | 50% greater |
| Enduring Stride | Leggings | III | Sprinting and jumping make you 15% less hungry | 75% less |
| Bounding | Leggings | II | While you sprint you have Jump Boost of the same level | Jump Boost III |
| Bulwark | Leggings | IV | 10% knockback resistance | 100% |
| Cinderwalk | Boots | II | Still lava within 2 + level blocks below you hardens into a crust of crying obsidian; magma blocks and campfires do not burn you | 8 blocks |
| Swiftclimb | Boots | III | You climb ladders, vines and scaffolding 25% faster | 150% faster |
| Stomp | Boots | III | Landing from a fall that hurts, hostile creatures within 2 blocks take 20% of the fall's damage; your own is unchanged | 100% |
| Hardihood | Any piece | III | Half a heart more maximum health; each piece adds its own | 10 hearts in all |

## Notes

- Cinderwalk cannot be on the same boots as Frost Walker. Its crust cracks back into lava 10 seconds after no one stands near it, and breaking it gives nothing but the lava again; pistons cannot move it.
- Reflex catches the arrows of any creature, but a player's arrow only if it could have been picked up.
- Unnoticed hides you only from creatures that would seek you out. A creature you strike still turns on you.
- For Waylay, "from behind" means facing the same way as the foe, within about 60°; a mob that is chasing someone else counts as not targeting you.
- Ready Hand also takes the charcoal Collier gives.
- The creatures of the sea, for Pearl-diver, are guardians, elder guardians, drowned, squid, glow squid, cod, salmon, pufferfish and tropical fish.
- Tidegate cannot be on the same trident as Riptide, for a Riptide trident cannot be thrown.
- Each enchantment can be switched off in the config by its id, as race items are (`race-items.disabled`).
