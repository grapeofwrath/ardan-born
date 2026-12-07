package dev.grapeofwrath.ardanborn.weapons;

import dev.grapeofwrath.ardanborn.items.Notices;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// Hithlain, the grey rope of Lórien: it holds fast where it's thrown, and draws you there.
public final class Hithlain extends Artifact {
    public Hithlain() {
        super("hithlain", "Hithlain", Template.of(RaceTemplate.MALLORN_LEAF),
                PlayerHeritage.SILVAN, Material.LEAD);
    }

    /// How long after a pull a fall does no harm.
    private static final long SAFE_MS = 4_000;
    /// Each pull costs hunger instead of waiting on a cooldown: exhaustion, of which 4 is one hunger point.
    private static final float EXHAUSTION = 4f;
    private static final float OWN_EXHAUSTION = 2f;
    /// As with sprinting, the rope can't be used at this hunger or below (3 shanks).
    private static final int WEARY_FOOD = 6;

    private final Map<UUID, Long> safeUntil = new HashMap<>();

    @Override
    protected List<String> flavor() {
        return List.of("Grey it is, and it does not fail.");
    }

    @Override
    protected List<String> lines() {
        return List.of("Right-click a block: you are drawn to it", "Each pull costs hunger");
    }

    @Override
    protected List<String> ownLines() {
        return List.of("Silvan Elves: from further, and for half the hunger");
    }

    /// A rope may be cast from either hand, leaving the other for a bow or blade.
    @Override
    protected boolean offHand() {
        return true;
    }

    @Override
    protected long cooldownMs(Player player) {
        return 0;
    }

    private @Nullable Location anchor(Player player) {
        RayTraceResult hit = player.rayTraceBlocks(own(player) ? 24 : 16, FluidCollisionMode.NEVER);
        return hit == null ? null : hit.getHitPosition().toLocation(player.getWorld());
    }

    @Override
    protected boolean ready(Player player) {
        if (player.isInsideVehicle()) return false;
        if (player.getFoodLevel() <= WEARY_FOOD && player.getGameMode() != GameMode.CREATIVE) {
            Notices.actionBar(player, Component.text("You are too weary to climb", NamedTextColor.GRAY));
            return false;
        }
        if (anchor(player) != null) return true;
        Notices.actionBar(player, Component.text("The rope finds no hold", NamedTextColor.GRAY));
        return false;
    }

    @Override
    protected void use(Player player) {
        Location anchor = anchor(player);
        if (anchor == null) return;
        Vector pull = anchor.toVector().subtract(player.getLocation().toVector());
        double distance = pull.length();
        if (distance < 0.5) return;
        // Enough speed to arrive against drag, and a lift against gravity.
        Vector velocity = pull.normalize().multiply(Math.min(2.2, 0.35 + distance * 0.085));
        player.setVelocity(velocity.setY(Math.min(1.6, velocity.getY() + 0.35)));
        player.setFallDistance(0);
        player.setExhaustion(player.getExhaustion() + (own(player) ? OWN_EXHAUSTION : EXHAUSTION));
        safeUntil.put(player.getUniqueId(), System.currentTimeMillis() + SAFE_MS);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_CROSSBOW_SHOOT, 0.8f, 1.4f);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL || !(event.getEntity() instanceof Player player)) return;
        Long until = safeUntil.remove(player.getUniqueId());
        if (until != null && System.currentTimeMillis() < until) event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        safeUntil.remove(event.getPlayer().getUniqueId());
    }
}
