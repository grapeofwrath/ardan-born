package dev.grapeofwrath.ardanborn.heritage.powers.apothecary;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.heritage.powers.silvan.WineOfDorwinion;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;

/** Apothecary: their draughts are the stronger for their lore. */
public final class PotionMaster extends BasePower {
    public static final String ID = "potion_master";

    public PotionMaster() {
        super(ID, "Potion Master",
                "The virtue of herbs is better known to you than to others. The potions you drink and throw are one level stronger, and last twice as long.");
    }

    @Override
    public void hooks(Hooks hooks) {
        // Drunk: put back stronger a tick later. That one comes with cause PLUGIN, so it isn't raised again.
        hooks.onActive(EntityPotionEffectEvent.class, Powers::self, (p, e) -> {
            PotionEffect added = e.getNewEffect();
            if (added == null || e.getCause() != EntityPotionEffectEvent.Cause.POTION_DRINK) return;
            e.setCancelled(true);
            PotionEffect stronger = strengthen(added, WineOfDorwinion.factor(p));
            p.getScheduler().run(Effects.plugin(), _ -> p.addPotionEffect(stronger), null);
        });
        // Thrown: the potion itself is made stronger, for whoever it lands on.
        hooks.onActive(ProjectileLaunchEvent.class,
                e -> e.getEntity() instanceof ThrownPotion potion && potion.getShooter() instanceof Player p ? p : null,
                (_, e) -> {
                    ThrownPotion potion = (ThrownPotion) e.getEntity();
                    PotionMeta meta = potion.getPotionMeta();
                    List<PotionEffect> effects = new ArrayList<>();
                    PotionType base = meta.getBasePotionType();
                    if (base != null) effects.addAll(base.getPotionEffects());
                    effects.addAll(meta.getCustomEffects());
                    if (effects.isEmpty()) return;
                    meta.setBasePotionType(null);
                    meta.clearCustomEffects();
                    for (PotionEffect effect : effects) meta.addCustomEffect(strengthen(effect, 1), true);
                    potion.setPotionMeta(meta);
                });
    }

    /// One level stronger and twice as long, and longer again by `longer` (a Silvan's Wine of Dorwinion).
    private static PotionEffect strengthen(PotionEffect effect, double longer) {
        PotionEffect raised = effect.withAmplifier(effect.getAmplifier() + 1);
        return effect.isInfinite() ? raised : raised.withDuration((int) Math.round(effect.getDuration() * 2 * longer));
    }
}
