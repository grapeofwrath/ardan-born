package dev.grapeofwrath.ardanborn.items.lore;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

/// A Púkel-man, one of the carved stone wardens of the Drúedain. Placed, it is a block of chiseled tuff,
/// and no monster is born of the darkness within 12 blocks of it. Spawners and raids are not hindered.
///
/// The places of the statues are kept in each chunk's persistent data, as packed block positions, so they
/// survive restarts. Breaking or blowing one up gives the item back. Pistons and endermen may move it, but then
/// it is only tuff.
public final class PukelMan extends LoreItem {
    private static final Material BLOCK = Material.CHISELED_TUFF;
    private static final int RANGE = 12;
    private final NamespacedKey statues = key("statues");

    public PukelMan() {
        super("pukel_man", "Púkel-man", TextColor.color(0xA8A49A), ItemRarity.UNCOMMON, Material.PRISMARINE_CRYSTALS,
                BLOCK, 16);
    }

    @Override
    protected List<String> flavor() {
        return List.of("Squat and grim it sits, and the", "creatures of the dark shun it.");
    }

    @Override
    protected List<String> uses() {
        return List.of("Set it down: no monster is born", "of the darkness near it");
    }

    @Override
    protected void setUp(Plugin plugin) {
        NamespacedKey key = key("recipe");
        ShapedRecipe recipe = new ShapedRecipe(key, create());
        recipe.shape(" P ", "SAS", "SSS");
        recipe.setIngredient('P', Material.CARVED_PUMPKIN);
        recipe.setIngredient('A', Material.AMETHYST_BLOCK);
        recipe.setIngredient('S', Material.STONE);
        addRecipe(recipe, key);
    }

    // ------------------------------------------------------------------ where the statues stand

    /// A block's place within its chunk: x and z (0-15) and y.
    private static long pack(Block block) {
        return ((long) (block.getX() & 0xF) << 40) | ((long) (block.getZ() & 0xF) << 32) | (block.getY() & 0xFFFFFFFFL);
    }

    private static Block unpack(Chunk chunk, long packed) {
        return chunk.getBlock((int) ((packed >> 40) & 0xF), (int) (packed & 0xFFFFFFFFL), (int) ((packed >> 32) & 0xF));
    }

    private List<Long> statuesIn(Chunk chunk) {
        List<Long> found = chunk.getPersistentDataContainer().get(statues, PersistentDataType.LIST.longs());
        return found == null ? new ArrayList<>() : new ArrayList<>(found);
    }

    private void save(Chunk chunk, List<Long> list) {
        PersistentDataContainer pdc = chunk.getPersistentDataContainer();
        if (list.isEmpty()) pdc.remove(statues);
        else pdc.set(statues, PersistentDataType.LIST.longs(), list);
    }

    private boolean isStatue(Block block) {
        return block.getType() == BLOCK && statuesIn(block.getChunk()).contains(pack(block));
    }

    /// Whether a statue stands within range of this place. Only chunks already loaded are looked at; a
    /// monster can't spawn in an unloaded one anyway.
    private boolean guarded(Location at) {
        World world = at.getWorld();
        int cx = at.getBlockX() >> 4, cz = at.getBlockZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!world.isChunkLoaded(cx + dx, cz + dz)) continue;
                Chunk chunk = world.getChunkAt(cx + dx, cz + dz);
                List<Long> list = statuesIn(chunk);
                // Statues pushed by a piston, carried off by an enderman or removed with an editing tool are
                // forgotten, so that a block of tuff set there later isn't taken for one.
                if (list.removeIf(packed -> unpack(chunk, packed).getType() != BLOCK)) save(chunk, list);
                for (long packed : list) {
                    Location statue = unpack(chunk, packed).getLocation().add(0.5, 0.5, 0.5);
                    if (statue.distanceSquared(at) <= RANGE * RANGE) return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ setting and taking up

    @EventHandler(priority = EventPriority.LOW)
    public void onSet(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || !is(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        Block against = event.getClickedBlock();
        if (event.getHand() != EquipmentSlot.HAND || against == null || !enabled()) return;
        Block place = against.isReplaceable() ? against : against.getRelative(event.getBlockFace());
        if (!place.isReplaceable() || !place.getWorld().getNearbyEntities(place.getBoundingBox()).isEmpty()) return;
        BlockState before = place.getState();
        ItemStack hand = player.getInventory().getItemInMainHand();
        place.setType(BLOCK);
        BlockPlaceEvent check = new BlockPlaceEvent(place, before, against, hand, player, true, EquipmentSlot.HAND);
        if (!check.callEvent() || !check.canBuild()) {
            before.update(true, false);
            return;
        }
        List<Long> list = statuesIn(place.getChunk());
        list.add(pack(place));
        save(place.getChunk(), list);
        place.getWorld().playSound(place.getLocation(), Sound.BLOCK_TUFF_PLACE, 1f, 0.8f);
        if (player.getGameMode() != GameMode.CREATIVE) hand.subtract();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!isStatue(block)) return;
        List<Long> list = statuesIn(block.getChunk());
        list.remove(pack(block));
        save(block.getChunk(), list);
        event.setDropItems(false);
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), create());
        }
    }

    /// A statue blown apart drops as itself, not as plain tuff.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        blownUp(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        blownUp(event.blockList());
    }

    private void blownUp(List<Block> blocks) {
        blocks.removeIf(block -> {
            if (!isStatue(block)) return false;
            List<Long> list = statuesIn(block.getChunk());
            list.remove(pack(block));
            save(block.getChunk(), list);
            block.setType(Material.AIR);
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), create());
            return true;
        });
    }

    // ------------------------------------------------------------------ the warding

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.NATURAL
                || !(event.getEntity() instanceof Enemy)) return;
        if (guarded(event.getLocation())) event.setCancelled(true);
    }
}
