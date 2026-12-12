# The Loremaster's enchantments, given by component, and the Staff of Gandalf.
from playtest import *

setup()
sect("enchants")


def ench(item, enchant, level):
    """A vanilla item with one of our enchantments, for hold() or a slot."""
    return f'minecraft:{item}[minecraft:enchantments={{"ardanborn:{enchant}":{level}}}]'


def mod(attribute, key):
    return num(r(f"attribute {P} minecraft:{attribute} modifier value get ardanborn:{key}"), r"is ([-\d.]+)")


heritage("human")
here()

# Registered: /enchant knows them, and they fit only their items.
hold("minecraft:diamond_sword")
ok("Applied" in r(f"enchant {P} ardanborn:thirst 3"), "enchant Thirst on a sword")
hold("minecraft:diamond_pickaxe")
ok("Applied" not in r(f"enchant {P} ardanborn:thirst 1"), "no Thirst on a pickaxe")

# Melee
hold(ench("diamond_sword", "giant_slayer", 5))
mob("husk")
near(hit(10), 12.5, "Giant-slayer V +25% vs a bigger foe")
mob("husk", hp=10, max=10)
near(hit(4), 4, "Giant-slayer nothing vs a smaller foe")
hold(ench("diamond_sword", "fell_blow", 3))
mob("husk")
got = []
for _ in range(4):
    got.append(hit(10))
    nap(0.6)  # past the mob's invulnerable ticks
near(got[0], 10, "Fell Blow first hit")
near(got[1], 11.2, "Fell Blow second hit +12%")
near(got[3], 13.6, "Fell Blow fourth hit +36%")
hold(ench("diamond_sword", "giant_slayer", 99))
mob("husk")
near(hit(10), 17.5, "Giant-slayer capped at +75%")

# Tools and armor held or worn
hold(ench("diamond_pickaxe", "deepdelver", 3))
nap(0.7)
near(mod("block_break_speed", "enchant_deepdelver"), 0.3, "Deepdelver III below Y 0")
hold("")
nap(0.7)
ok(mod("block_break_speed", "enchant_deepdelver") is None, "Deepdelver gone when put away")
r(f"item replace entity {P} armor.legs with " + ench("diamond_leggings", "bulwark", 4)[len("minecraft:"):])
r(f"item replace entity {P} armor.chest with " + ench("diamond_chestplate", "hardihood", 3)[len("minecraft:"):])
r(f"item replace entity {P} armor.head with " + ench("diamond_helmet", "hardihood", 2)[len("minecraft:"):])
nap(0.7)
near(mod("knockback_resistance", "enchant_bulwark"), 0.4, "Bulwark IV")
near(mod("max_health", "enchant_hardihood"), 5, "Hardihood III + II")
r(f"item replace entity {P} armor.head with " + ench("diamond_helmet", "iron_will", 3)[len("minecraft:"):])
r(f"effect give {P} minecraft:poison 10")
d = num(r(f'data get entity {P} active_effects[{{id:"minecraft:poison"}}].duration'), r"data: (\d+)", int)
near(d or 0, 140, "Iron Will III: poison 10s lasts 7s", 3)
r(f"effect clear {P}")
wear()
nap(0.7)
ok(mod("max_health", "enchant_hardihood") is None, "Hardihood gone when taken off")

# Staff of Gandalf
here()
mob("husk")
r("tp @e[tag=v] 3.5 -60 0.5")
hold("staff_of_gandalf")
face(0, -60)
vh = hp()
rc()
near(vh - hp(), 12, "Staff of Gandalf undead", .1)
has("@e[tag=v,limit=1]", "glowing", "Staff glow")
vh = hp()
rc()
near(vh - hp(), 0, "Staff rests 30s")
hold("")
set_class("herbalist")
summary()
