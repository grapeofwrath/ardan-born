package dev.grapeofwrath.ardanborn.heritage.powers.apothecary;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/// Apothecary: what is brewed beneath the full moon is stronger. A brew that finishes at night under a full moon,
/// with open sky over the stand, for an Apothecary who loaded it (as [SparingHand] records), comes out one level
/// above the highest that vanilla brews of each effect; an effect that has only one level lasts twice as long.
public final class MoonBrewed extends BasePower {
    public static final String ID = "moon_brewed";
    /// Resistance IV: 80% less damage, as the strong Turtle Master already gives.
    private static final int MAX_RESISTANCE = 3;
    /// For each potion family (strength, long_strength and strong_strength are one) and effect, the highest
    /// amplifier vanilla brews.
    private static final Map<String, Integer> VANILLA_MAX = new HashMap<>();
    static {
        for (PotionType type : PotionType.values()) {
            for (PotionEffect effect : type.getPotionEffects()) {
                VANILLA_MAX.merge(slot(family(type), effect.getType()), effect.getAmplifier(), Math::max);
            }
        }
    }

    public MoonBrewed() {
        super(ID, "Moon-brewed",
                "What is brewed beneath the full moon is stronger. A brew that you loaded, finished at night under the open sky and a full moon, comes out one level above its usual maximum.");
    }

    @Override
    public void hooks(Hooks hooks) {
        // HIGH, before Sparing Hand looks on at MONITOR.
        hooks.always(BrewEvent.class, EventPriority.HIGH, true, e -> {
            Block block = e.getBlock();
            if (!moonlit(block)) return;
            Player brewer = SparingHand.brewer(block);
            if (brewer == null || !PlayerHeritage.has(brewer, ID)) return;
            boolean any = false;
            for (ItemStack result : e.getResults()) any |= raise(result);
            if (!any) return;
            var at = block.getLocation().add(0.5, 1.0, 0.5);
            block.getWorld().spawnParticle(Particle.END_ROD, at, 12, 0.2, 0.3, 0.2, 0.02);
            block.getWorld().playSound(at, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.7f, 1.4f);
        });
    }

    /// Night, a full moon, and nothing above the stand but sky.
    private static boolean moonlit(Block block) {
        World world = block.getWorld();
        return Powers.isNight(world) && Powers.moonPhase(world) == 0
                && world.getHighestBlockYAt(block.getLocation()) <= block.getY();
    }

    /// Makes a brewed potion moon-strong. False if it isn't a potion with effects.
    private static boolean raise(ItemStack item) {
        if (item == null || !(item.getItemMeta() instanceof PotionMeta meta)) return false;
        List<PotionEffect> effects = new ArrayList<>();
        PotionType base = meta.getBasePotionType();
        if (base != null) effects.addAll(base.getPotionEffects());
        effects.addAll(meta.getCustomEffects());
        if (effects.isEmpty()) return false;
        String family = base == null ? null : family(base);
        if (meta.getColor() == null) meta.setColor(effects.getFirst().getType().getColor());
        // Without a base type the name would be lost; the custom name keeps "Potion of Strength" and its kin.
        if (family != null && meta.getCustomPotionName() == null) meta.setCustomPotionName(family);
        meta.setBasePotionType(null);
        meta.clearCustomEffects();
        for (PotionEffect effect : effects) meta.addCustomEffect(moonStrong(family, effect), true);
        List<Component> lore = new ArrayList<>(meta.hasLore() ? meta.lore() : List.of());
        lore.addFirst(Component.text("Moon-brewed", TextColor.color(0xC8D7E6)).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        return true;
    }

    /// One level above the family's highest, or for an effect that has but one level, twice as long.
    private static PotionEffect moonStrong(@Nullable String family, PotionEffect effect) {
        int max = family == null ? effect.getAmplifier()
                : VANILLA_MAX.getOrDefault(slot(family, effect.getType()), effect.getAmplifier());
        if (effect.getType().isInstant() || max > 0) {
            int raised = Math.max(effect.getAmplifier(), max) + 1;
            // Resistance V would turn every blow aside.
            if (effect.getType().equals(PotionEffectType.RESISTANCE)) raised = Math.min(raised, MAX_RESISTANCE);
            return effect.withAmplifier(raised);
        }
        return effect.isInfinite() ? effect : effect.withDuration(effect.getDuration() * 2);
    }

    /// "strength" for strength, long_strength and strong_strength.
    private static String family(PotionType type) {
        return type.getKey().getKey().replaceFirst("^(long|strong)_", "");
    }

    private static String slot(String family, PotionEffectType effect) {
        return family + "/" + effect.getKey().getKey();
    }
}
