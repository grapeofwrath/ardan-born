package dev.grapeofwrath.ardanborn.heritage.powers.dwarf;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffectType;

/** Dwarves: the axe is the dwarves' weapon. */
public final class AxeOfDurin extends BasePower {
    public AxeOfDurin() {
        super("axe_of_durin", "Axe of Durin",
                "The axe was ever dear to Durin's folk. In your hand it strikes 20% the harder, and those it bites go slowly for a while.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDamageByEntityEvent.class, Powers::meleeBy, (p, e) -> {
            if (!p.getInventory().getItemInMainHand().getType().name().endsWith("_AXE")) return;
            e.setDamage(e.getDamage() * 1.2);
            if (e.getEntity() instanceof LivingEntity victim) Powers.effect(victim, PotionEffectType.SLOWNESS, 40, 0);
        });
    }
}
