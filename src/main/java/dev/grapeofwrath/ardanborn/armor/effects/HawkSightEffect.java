package dev.grapeofwrath.ardanborn.armor.effects;

import dev.grapeofwrath.ardanborn.armor.ArmorTier;
import dev.grapeofwrath.ardanborn.armor.SetEffect;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// Helmet: the hostile creatures you look at are marked. An Eagle's gaze reaches twice as far, and marks for twice as
/// long. Eagles see in the dark when high up with or without it ([dev.grapeofwrath.ardanborn.heritage.powers.great_eagle.EyesOfManwe]).
///
/// The helmet is a spyglass (see [dev.grapeofwrath.ardanborn.armor.sets.ThorondorSet]), so it also zooms
/// when held and used. That part is vanilla and needs no code.
public final class HawkSightEffect implements SetEffect {
    private static final int RANGE = 32;
    private static final int EAGLE_RANGE = 64;
    /// How long a mark lasts, in ticks: 5 seconds, or 10 for an Eagle.
    private static final int MARK_TICKS = 100;
    private static final int EAGLE_MARK_TICKS = 200;
    /// Look for a target every this many effect ticks (each is 2 game ticks).
    private static final int EVERY = 5;

    private final Map<UUID, Integer> counters = new HashMap<>();

    private static final String EFFECT_ID = "hawk_sight";

    @Override
    public String id() {
        return EFFECT_ID;
    }

    @Override
    public String name() {
        return "Hawk-sight";
    }

    @Override
    public List<Component> describe(ArmorTier tier) {
        return List.of(
                Component.text("Monsters glow beneath your gaze"),
                Component.text("In the hand, it sees afar"),
                Component.text("Eagles: farther, and for longer"));
    }

    @Override
    public void tick(Player player, ArmorTier tier) {
        int count = counters.merge(player.getUniqueId(), 1, Integer::sum);
        if (count % EVERY != 0) return;

        boolean eagle = PlayerHeritage.is(player, PlayerHeritage.GREAT_EAGLE);
        Entity target = player.getTargetEntity(eagle ? EAGLE_RANGE : RANGE);
        if (target instanceof Monster monster) {
            monster.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, eagle ? EAGLE_MARK_TICKS : MARK_TICKS,
                    0, true, false, false));
        }
    }

    @Override
    public void onUnequip(Player player) {
        counters.remove(player.getUniqueId());
    }
}
