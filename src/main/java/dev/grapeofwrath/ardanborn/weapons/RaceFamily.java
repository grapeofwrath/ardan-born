package dev.grapeofwrath.ardanborn.weapons;

import dev.grapeofwrath.ardanborn.armor.ArmorSet;
import dev.grapeofwrath.ardanborn.armor.ArmorSets;
import dev.grapeofwrath.ardanborn.armor.sets.AlqualondeSet;
import dev.grapeofwrath.ardanborn.armor.sets.ArkenstoneSet;
import dev.grapeofwrath.ardanborn.armor.sets.CarrockSet;
import dev.grapeofwrath.ardanborn.armor.sets.CitadelSet;
import dev.grapeofwrath.ardanborn.armor.sets.EdorasSet;
import dev.grapeofwrath.ardanborn.armor.sets.GondolinSet;
import dev.grapeofwrath.ardanborn.armor.sets.LorienSet;
import dev.grapeofwrath.ardanborn.armor.sets.MithrilSet;
import dev.grapeofwrath.ardanborn.armor.sets.ThorondorSet;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/// An ancestry's race items: the template, the armor set, weapon and tool it makes (as on the wiki's Race items
/// page). Not every weapon or tool is a [RaceItem], so the families are listed here rather than derived.
///
/// `people` is the ancestry's heritage id; `plural` names its folk in game text ("Heirlooms of the Dwarves").
public record RaceFamily(String people, String plural, String armorSet, String weapon, String tool) {

    public static final List<RaceFamily> ALL = List.of(
            new RaceFamily(PlayerHeritage.DUNEDAIN, "Dúnedain", CitadelSet.ID, "anduril", HornOfGondor.ID),
            new RaceFamily(PlayerHeritage.ROHIRRIM, "Rohirrim", EdorasSet.ID, "spear_of_the_mark", "barding_of_the_mark"),
            new RaceFamily(PlayerHeritage.NOLDOR, "Noldor", GondolinSet.ID, "orcrist", PhialOfGaladriel.ID),
            new RaceFamily(PlayerHeritage.SILVAN, "Silvan Elves", LorienSet.ID, "bow_of_the_galadhrim", "hithlain"),
            new RaceFamily(PlayerHeritage.TELERI, "Teleri", AlqualondeSet.ID, SpearOfTheHavens.SPEAR_ID, "net_of_the_havens"),
            new RaceFamily(PlayerHeritage.DWARF, "Dwarves", ArkenstoneSet.ID, "axe_of_azaghal", ArkenstonePickaxe.ID),
            new RaceFamily(PlayerHeritage.HOBBIT, "Hobbits", MithrilSet.ID, "sting", "longbottom_pipe"),
            new RaceFamily(PlayerHeritage.GREAT_EAGLE, "Great Eagles", ThorondorSet.ID, Aeglos.ID, "breath_of_manwe"),
            new RaceFamily(PlayerHeritage.BEORNING, "Beornings", CarrockSet.ID, HuntingBow.ID, "skin_changers_claw"));

    /// The family whose template this is, or null.
    public static @Nullable RaceFamily ofTemplate(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return null;
        for (RaceFamily family : ALL) {
            ToolUpgrade weapon = family.weaponItem();
            if (weapon != null && weapon.isTemplate(item)) return family;
        }
        return null;
    }

    public @Nullable ToolUpgrade weaponItem() {
        return ToolUpgrades.byId(weapon);
    }

    public @Nullable ToolUpgrade toolItem() {
        return ToolUpgrades.byId(tool);
    }

    public @Nullable ArmorSet set() {
        return ArmorSets.byId(armorSet);
    }

    /// A fresh template, made through the weapon (every item of a family shares one template).
    public ItemStack template() {
        ToolUpgrade weapon = weaponItem();
        return weapon == null ? ItemStack.empty() : weapon.template();
    }
}
