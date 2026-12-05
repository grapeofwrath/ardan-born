package dev.grapeofwrath.ardanborn.heritage.powers.silvan;

import com.destroystokyo.paper.event.server.ServerTickStartEvent;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Silvan Elves: walk into any solid block and climb it as up a ladder; sneak to hold on. */
public final class TreeClimber extends BasePower {
    private static final String ID = "tree_climber";
    /// Upward speed while climbing, in blocks per tick: a ladder's.
    private static final double CLIMB_SPEED = 0.2;
    /// How far ahead of the feet a wall is felt.
    private static final double REACH = 0.45;

    public TreeClimber() {
        super(ID, "Tree-climber",
                "Any wall that you meet you climb as though it were a ladder, and if you sneak you hold fast upon it.");
    }

    @Override
    public void hooks(Hooks hooks) {
        // Every tick, not once a second like tick(), so the climb is smooth.
        hooks.always(ServerTickStartEvent.class, e -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (PlayerHeritage.has(player, ID)) climb(player);
            }
        });
    }

    private static void climb(Player player) {
        if (player.isDead() || player.isFlying() || player.isGliding() || player.isInsideVehicle()
                || player.isSwimming() || !againstWall(player)) return;
        Vector velocity = player.getVelocity();
        if (player.isSneaking()) {
            if (!player.getLocation().subtract(0, 0.05, 0).getBlock().isPassable()) return; // standing
            velocity.setY(Math.max(velocity.getY(), 0));
        } else if (player.getCurrentInput().isForward()) {
            velocity.setY(Math.max(velocity.getY(), CLIMB_SPEED));
        } else {
            return;
        }
        player.setVelocity(velocity);
        player.setFallDistance(0);
    }

    /// A solid block just ahead of the player, at the height of their feet or their head.
    private static boolean againstWall(Player player) {
        Location at = player.getLocation();
        Vector ahead = at.getDirection().setY(0);
        if (ahead.lengthSquared() < 1.0E-4) return false;
        ahead.normalize().multiply(REACH);
        Location feet = at.clone().add(ahead).add(0, 0.1, 0);
        Location head = feet.clone().add(0, 1.0, 0);
        return feet.getBlock().isSolid() || head.getBlock().isSolid();
    }
}
