"""The race items menu: swap hands with a template opens it and keeps the template in hand; other items swap as
usual; the recipe view lets nothing out."""
from playtest import *

setup()
heritage("dwarf")


def main_is(item):
    return "passed" in r(f'execute if items entity {P} weapon.mainhand *[custom_data~{{PublicBukkitValues:{{"ardanborn:item":"{item}"}}}}]').lower()


def off_empty():
    return "failed" in r(f"execute if items entity {P} weapon.offhand *").lower()


def ours(item):
    return num(r(f'clear {P} *[custom_data~{{PublicBukkitValues:{{"ardanborn:item":"{item}"}}}}] 0'),
               r"Found (\d+)", int) or 0


def press_f():
    xdo("key 1")
    nap(.4)
    xdo("key f")
    nap(.8)


if section("swap"):
    r(f"clear {P}")
    hold("arkenstone")
    press_f()
    ok(main_is("arkenstone") and off_empty(), "F with your template keeps it in hand")
    xdo("key Escape")
    nap(.5)

    hold("mallorn_leaf")
    press_f()
    ok(main_is("mallorn_leaf") and off_empty(), "F with another people's template keeps it in hand")
    xdo("key Escape")
    nap(.5)

    r(f"clear {P}")
    hold("minecraft:diamond_sword")
    press_f()
    ok("passed" in r(f"execute if items entity {P} weapon.offhand minecraft:diamond_sword").lower(),
       "F with a plain item swaps it")

    r(f"clear {P}")
    hold("phial_of_galadriel")
    press_f()
    ok("passed" in r(f'execute if items entity {P} weapon.offhand *[custom_data~{{PublicBukkitValues:{{"ardanborn:item":"phial_of_galadriel"}}}}]').lower(),
       "F with the Phial still swaps it")
    r(f"clear {P}")

if section("recipe"):
    # Axe of Azaghal is the right-hand button of the dialog's third row. The recipe view is drawn one way with the
    # resource pack and another without, so every grab is tried at the spots of both.
    r(f"clear {P}")
    for g in ("arkenstone", "axe_of_azaghal_diamond"):
        r(f"ardanborn give {P} {g}")
    press_f()
    xdo("mousemove 577 287 click 1")
    nap(1.2)
    before = (ours("axe_of_azaghal"), ours("arkenstone"))
    for template, result, netherite in (((319, 143), (463, 143), (463, 179)),    # without the pack
                                        ((319, 125), (499, 125), (499, 160))):   # with it
        xdo(f"mousemove {result[0]} {result[1]} click 1")
        nap(.4)
        xdo(f"mousemove {template[0]} {template[1]} keydown shift click 1 keyup shift")
        nap(.4)
        xdo(f"mousemove {netherite[0]} {netherite[1]} key 5")
        nap(.4)
        xdo(f"mousemove {result[0]} {result[1]} key q")
        nap(.4)
    ok((ours("axe_of_azaghal"), ours("arkenstone")) == before == (1, 1), "nothing leaves the recipe view",
       str(before))
    ok("failed" in r("execute if entity @e[type=item,name=\"Axe of Azaghâl\"]").lower(), "nothing dropped")
    xdo("key Escape")
    nap(.5)
    r(f"clear {P}")

summary()
