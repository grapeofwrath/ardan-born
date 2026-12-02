package dev.grapeofwrath.ardanborn.heritage.powers.silvan;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.potion.PotionEffectType;

/** Silvan Elves: the waybread of the Elves. */
public final class Lembas extends BasePower {
    private final Cooldown cooldown = Cooldown.forPower("Lembas");

    public Lembas() {
        super("lembas", "Lembas",
                "In your hands bread becomes the waybread of the Elves: it fills you wholly, and for a little while it heals you. Once in a minute only has it this virtue.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(PlayerItemConsumeEvent.class, PlayerItemConsumeEvent::getPlayer, (p, e) -> {
            if (e.getItem().getType() != Material.BREAD) return;
            if (!cooldown.tryUseQuiet(p, 60_000)) return;
            // Vanilla adds the bread's food after this event, so top up on the next tick.
            p.getScheduler().run(Effects.plugin(), _ -> {
                p.setFoodLevel(20);
                p.setSaturation(20f);
            }, null);
            Powers.effect(p, PotionEffectType.REGENERATION, 100, 0);
            p.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, p.getLocation().add(0, 1, 0), 8, 0.3, 0.4, 0.3, 0);
        });
    }
}
