package dev.grapeofwrath.ardanborn.enchantments;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Levelled;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/// Cinderwalk (boots): as Frost Walker over water, so over lava. Still lava within 2 + level blocks below you
/// becomes a crust of crying obsidian, which cracks back into lava some 10 seconds after no one stands near it.
/// The crust gives nothing when broken (it turns back to lava), and pistons can't move it. Magma blocks and
/// campfires don't burn the wearer.
public final class Cinderwalk implements Listener {
    private static final Material CRUST = Material.CRYING_OBSIDIAN;
    private static final long LASTS_MS = 10_000;
    private static final int MAX_RADIUS = 8;
    /// How near a player must be to keep a crust from cracking.
    private static final double KEEP_RANGE = 2.5;

    /// Each crust block, and when someone was last near it.
    private final Map<Location, Long> crusts = new HashMap<>();

    public void start(Plugin plugin) {
        Bukkit.getScheduler().runTaskTimer(plugin, this::crack, 20, 20);
    }

    public void shutdown() {
        for (Location at : crusts.keySet()) revert(at.getBlock());
        crusts.clear();
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        Location from = event.getFrom();
        if (to.getBlockX() == from.getBlockX() && to.getBlockY() == from.getBlockY() && to.getBlockZ() == from.getBlockZ()) return;
        Player player = event.getPlayer();
        if (!player.isOnGround()) return;
        int level = CustomEnchant.CINDERWALK.worn(player);
        if (level <= 0) return;
        int radius = Math.min(2 + level, MAX_RADIUS);
        World world = to.getWorld();
        int cx = to.getBlockX(), y = to.getBlockY() - 1, cz = to.getBlockZ();
        long now = System.currentTimeMillis();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                Block block = world.getBlockAt(cx + dx, y, cz + dz);
                if (block.getType() == CRUST && crusts.containsKey(block.getLocation())) {
                    crusts.put(block.getLocation(), now);
                } else if (stillLava(block) && block.getRelative(BlockFace.UP).getType().isAir()) {
                    block.setType(CRUST, false);
                    crusts.put(block.getLocation(), now);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        // Paper reports both as CONTACT, so the damage type tells them apart.
        var type = event.getDamageSource().getDamageType();
        if (type != DamageType.HOT_FLOOR && type != DamageType.CAMPFIRE) return;
        if (CustomEnchant.CINDERWALK.worn(player) > 0) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (crusts.remove(block.getLocation()) == null) return;
        event.setCancelled(true);
        revert(block);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPush(BlockPistonExtendEvent event) {
        if (anyCrust(event.getBlocks())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPull(BlockPistonRetractEvent event) {
        if (anyCrust(event.getBlocks())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> crusts.containsKey(block.getLocation()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> crusts.containsKey(block.getLocation()));
    }

    @EventHandler
    public void onUnload(ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();
        for (Iterator<Location> it = crusts.keySet().iterator(); it.hasNext(); ) {
            Location at = it.next();
            if (at.getWorld() == chunk.getWorld() && at.getBlockX() >> 4 == chunk.getX() && at.getBlockZ() >> 4 == chunk.getZ()) {
                revert(at.getBlock());
                it.remove();
            }
        }
    }

    private void crack() {
        if (crusts.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Iterator<Map.Entry<Location, Long>> it = crusts.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Location, Long> crust = it.next();
            Location at = crust.getKey();
            if (at.getBlock().getType() != CRUST) {
                it.remove();
                continue;
            }
            Location center = at.clone().add(0.5, 1, 0.5);
            if (!center.getNearbyPlayers(KEEP_RANGE).isEmpty()) {
                crust.setValue(now);
            } else if (now - crust.getValue() > LASTS_MS) {
                revert(at.getBlock());
                it.remove();
            }
        }
    }

    private boolean anyCrust(List<Block> blocks) {
        for (Block block : blocks) {
            if (crusts.containsKey(block.getLocation())) return true;
        }
        return false;
    }

    private static boolean stillLava(Block block) {
        return block.getType() == Material.LAVA && block.getBlockData() instanceof Levelled lava && lava.getLevel() == 0;
    }

    private static void revert(Block block) {
        if (block.getType() == CRUST) block.setType(Material.LAVA);
    }
}
