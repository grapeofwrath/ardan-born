---
title: "Commands"
---
| Command | Who can use it | What it does |
|---|---|---|
| `/adornments` | Everyone | Opens your [adornments](adornments.md) |
| `/heritage` | Everyone | Shows your [heritage](heritage.md) and its powers |
| `/pocket` | Hobbits | Opens [Baggins' Pocket](powers.md#baggins-pocket) |
| `/ardanborn` | Everyone | Shows the plugin version |
| `/ardanborn reload` | Ops (permission `ardanborn.reload`) | Applies an edited `config.yml` without a restart. See [Configuration](configuration.md) |
| `/ardanborn give <players> <item> [amount]` | Ops (permission `ardanborn.give`) | Gives ArdanBorn items |
| `/ardanborn models` | Ops (permission `ardanborn.give`) | Writes `item-models.json` to the plugin folder: every item id with the vanilla model it shows and its `custom_model_data`, for making a resource pack |
| `/ardanborn ring release <ring>` | Ops (permission `ardanborn.rings`) | Sends a unique Ring of Power, or the Silmaril, back into the loot pool |
| `/ardanborn cooldowns <player> [clear]` | Ops (permission `ardanborn.cooldowns`) | Lists the cooldowns a player is waiting on, from powers, items, armor and adornments, with the time left; with `clear`, makes them all ready again |
| `/heritage info`, `choose`, `set`, `give-mirror` | Ops (permission `ardanborn.heritage`) | See [below](#heritage). Also `/ardanborn heritage ...` |

## `/ardanborn give`

Vanilla `/give` can't create ArdanBorn items. Tab completion lists every item.

| Item id | Item |
|---|---|
| `star_of_elendil`, `banner_of_the_mark`, `light_of_the_trees`, `mallorn_leaf`, `pearl_of_osse`, `evenstar`, `arkenstone`, `mathom`, `white_hand`, `feather_of_thorondor`, `honey_of_beorn` | A race template: the [Star of Elendil](star-of-elendil.md), [Banner of the Mark](banner-of-the-mark.md), [Light of the Trees](light-of-the-trees.md), [Mallorn Leaf](mallorn-leaf.md), [Pearl of Ossë](pearl-of-osse.md), [Evenstar](evenstar.md), [Arkenstone](arkenstone.md), [Mathom](mathom.md), [White Hand](white-hand.md), [Feather of Thorondor](feather-of-thorondor.md) or [Honey of Beorn](honey-of-beorn.md) |
| `<set>_<material>`, e.g. `arkenstone_diamond_boots`, `alqualonde_netherite_helmet`, `thorondor_diamond_helmet` | A finished armor piece. Sets: `citadel`, `edoras`, `gondolin`, `lorien`, `alqualonde`, `imladris`, `arkenstone`, `mithril`, `isengard`, `thorondor`, `carrock`. E.g. `lorien_diamond_chestplate` is a Cloak of Lórien |
| `horn_of_gondor` | A Horn of Gondor |
| `barding_of_the_mark_diamond`, `barding_of_the_mark_netherite` | A Barding of the Mark |
| `phial_of_galadriel` | A Phial of Galadriel |
| `bridle_of_asfaloth` | A Bridle of Asfaloth |
| `bow_of_the_galadhrim` | A Bow of the Galadhrim |
| `spear_of_the_havens` | A Spear of the Havens |
| `arkenstone_pickaxe_diamond`, `arkenstone_pickaxe_netherite` | An Arkenstone Pickaxe |
| `scimitar_of_isengard_diamond`, `scimitar_of_isengard_netherite` | A Scimitar of Isengard |
| `aeglos_diamond`, `aeglos_netherite` | Aeglos |
| `hunting_bow` | A Hunting Bow |
| `anduril_<tier>`, `spear_of_the_mark_<tier>`, `orcrist_<tier>`, `hadhafang_<tier>`, `axe_of_azaghal_<tier>`, `sting_<tier>` | That weapon, `diamond` or `netherite` |
| `hithlain`, `net_of_the_havens`, `longbottom_pipe`, `orc_draught`, `breath_of_manwe`, `skin_changers_claw` | That artifact |
| `rune_stone_<rune>`, e.g. `rune_stone_westernesse` | A [rune-stone](cirth-runes.md). Runes: `westernesse`, `warning`, `frost`, `delving`, `harvest`, `vein`, `cleaving`, `breadth`, `ulmo`, `seeking`, `aule`, `anor` |
| `ring_<ring>`, e.g. `ring_one` | A [Ring of Power](rings-of-power.md). Rings: `seven`, `nine`, `narya`, `nenya`, `vilya`, `one`. Giving a unique ring (the Three or the One) makes that copy the current one, and any older copy crumbles |
| `diadem_of_elwing`, `winged_crown`, `circlet_of_idril`, `circlet_of_galadriel`, `crown_of_durin`, `circlet_of_arwen`, `circlet_of_feanor`, `circlet_of_theoden`, `white_gem_of_arwen`, `emeralds_of_girion`, `nauglamir`, `elessar`, `leaf_brooch_of_lorien`, `quiver_of_legolas`, `sams_pack`, `black_arrow_of_bard`, `cloak_of_tuor`, `grey_cloak_of_mithrandir`, `belt_of_boromir`, `sheath_belt_of_anduril`, `girdle_of_melian`, `barrow_blade_sheath`, `burglars_pouch`, `dragon_scale_of_smaug`, `gems_of_eregion`, `torc_of_eorl`, `elven_cloak_of_lorien`, `oakenshield`, `horn_of_boromir`, `belt_of_goldberry`, `tool_belt_of_telchar`, `pouch_of_longbottom_leaf`, `star_glass_of_earendil`, `box_of_lorien_earth`, `key_of_thrain`, `brooch_of_bombadil`, `acorn_of_fangorn`, `ferry_bell_of_bucklebury`, `honey_pot_of_beorn`, `key_of_bag_end` | That [adornment](adornments.md) |
| `lembas`, `ale_of_the_prancing_pony`, `rangers_salve`, `arrows_of_the_galadhrim`, `staff_of_radagast`, `pukel_man`, `healing_herbs`, `fish_and_chips`, `smoked_salmon`, `note_in_a_bottle`, `miruvor`, `map_of_moon_letters` | That item of [Provisions and Craft](provisions-and-craft.md) |
| `palantir`, `red_arrow`, `horn_of_ulumuri`, `stone_of_erech`, `dragon_helm_of_dor_lomin`, `dragon_scale_shield`, `boots_of_beren`, `silmaril` | That [relic](relics-of-old.md). Giving the Silmaril makes that copy the current one, and any older copy crumbles |
| `athelas` | A sprig of [athelas](morgul-wound.md#athelas) |
| `mirror_of_galadriel` | The [Mirror of Galadriel](heritage.md#choosing-anew) |

- `amount` is 1-64 and defaults to 1. Armor pieces come separately.
- What doesn't fit in the inventory drops at the player's feet.

Example: `/ardanborn give @s arkenstone_netherite_boots`

## `/ardanborn ring release`

`/ardanborn ring release <narya|nenya|vilya|one|silmaril>` sends a unique [Ring of Power](rings-of-power.md#unique-rings), or the [Silmaril](relics-of-old.md#silmaril), back into the loot pool, so it can be found again. Any copy still in the world crumbles: right away if it's dropped or carried by an online player, otherwise the first time it's seen.

For a unique ring or Silmaril nobody can reach. `/kill` doesn't work: a ring that is killed or cleared is put back where it was.

## `/heritage`

| Command | What it does |
|---|---|
| `/heritage info <player>` | Shows a player's heritage and powers |
| `/heritage choose <player>` | Opens the heritage screen for a player, with every layer free to change. They may keep what they have |
| `/heritage set <player> <layer> <heritage>` | Sets one layer at once, e.g. `/heritage set Steve class smith`. `none` clears the layer, and they choose it again on their next join |
| `/heritage give-mirror <player>` | Gives a [Mirror of Galadriel](heritage.md#choosing-anew) |

`set` closes the heritage screen if the player has it open.
