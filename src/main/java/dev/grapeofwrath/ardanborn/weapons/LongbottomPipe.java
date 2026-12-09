package dev.grapeofwrath.ardanborn.weapons;

import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.rings.RingBearer;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/// A pipe of Longbottom Leaf, shared with friends: it mends, and lightens the Shadow. A Hobbit's smoke
/// lingers, and all who come to it are fed and mended the longer.
public final class LongbottomPipe extends Artifact {
    private static final double SMOKE_RADIUS = 4;
    private static final int SMOKE_TICKS = 600;
    private static final int SMOKE_PERIOD_TICKS = 10;
    private static final int FED_FOOD = 4;
    private static final float FED_SATURATION = 4f;
    private static final int FED_REGENERATION_TICKS = 400;

    public LongbottomPipe() {
        super("longbottom_pipe", "Longbottom Pipe", Template.of(RaceTemplate.MATHOM),
                PlayerHeritage.HOBBIT, Material.STICK);
    }

    /// It is made from a stick, but looks like a pipe more than a stick does.
    @Override
    protected Material look() {
        return Material.BRUSH;
    }

    @Override
    protected List<String> flavor() {
        return List.of("Small comfort, yet the dark has no answer.");
    }

    @Override
    protected List<String> lines() {
        return List.of("Right-click: you and players near you", "are healed, and the Shadow is eased");
    }

    @Override
    protected List<String> ownLines() {
        return List.of("Hobbits: the smoke lingers a while longer,", "providing a little comfort of home.");
    }

    @Override
    protected long cooldownMs(Player player) {
        return 300_000;
    }

    @Override
    protected void use(Player player) {
        for (Player each : Effects.company(player, 6)) {
            Effects.potion(each, PotionEffectType.REGENERATION, 200, 0);
            RingBearer.addShadow(each, -5);
        }
        player.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, player.getEyeLocation(), 12, 0.3, 0.2, 0.3, 0.01);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_CAMPFIRE_CRACKLE, 1f, 1f);
        if (own(player)) linger(player.getLocation());
    }

    /// The smoke hangs where the pipe was lit. Each player who comes into it is fed once, and mended the
    /// longer.
    private static void linger(Location at) {
        Set<UUID> fed = new HashSet<>();
        int[] ticks = {0};
        Bukkit.getScheduler().runTaskTimer(Effects.plugin(), task -> {
            if (ticks[0] >= SMOKE_TICKS || !at.isWorldLoaded()) {
                task.cancel();
                return;
            }
            ticks[0] += SMOKE_PERIOD_TICKS;
            at.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, at.clone().add(0, 1, 0), 4,
                    SMOKE_RADIUS / 2, 0.5, SMOKE_RADIUS / 2, 0.005);
            for (Player near : at.getNearbyPlayers(SMOKE_RADIUS)) {
                if (near.isDead() || near.getGameMode() == GameMode.SPECTATOR || !fed.add(near.getUniqueId())) continue;
                near.setFoodLevel(Math.min(20, near.getFoodLevel() + FED_FOOD));
                near.setSaturation(Math.min(near.getFoodLevel(), near.getSaturation() + FED_SATURATION));
                Effects.potion(near, PotionEffectType.REGENERATION, FED_REGENERATION_TICKS, 0);
            }
        }, 0, SMOKE_PERIOD_TICKS);
    }
}
