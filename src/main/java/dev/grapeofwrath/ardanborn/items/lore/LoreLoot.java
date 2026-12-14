package dev.grapeofwrath.ardanborn.items.lore;

import dev.grapeofwrath.ardanborn.items.Summons;
import dev.grapeofwrath.ardanborn.items.rings.RingBearer;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseLootEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.function.Supplier;

/// Where the lore items and the Rings of Power are found: one list of every chest, vault and mob that may hold one, and the
/// chance of each. Each roll is made on its own, so one chest may hold two different things.
public final class LoreLoot implements Listener {
    /// `make` may return null when the item can't be found just now (a unique relic that already exists).
    private record Drop(Predicate<String> table, Supplier<ItemStack> make, double chance) {}

    private record MobDrop(EntityType type, Supplier<ItemStack> make, double chance) {}

    private static final List<Drop> CHESTS = new ArrayList<>();
    private static final List<Drop> VAULTS = new ArrayList<>();
    private static final List<MobDrop> MOBS = new ArrayList<>();

    /** A chest table by its exact path, e.g. `chests/igloo_chest`. */
    public static Predicate<String> table(String path) {
        return path::equals;
    }

    /** Every chest table whose path starts so, e.g. `chests/stronghold` for all three stronghold tables. */
    public static Predicate<String> tables(String prefix) {
        return path -> path.startsWith(prefix);
    }

    public static void chest(Predicate<String> table, Supplier<ItemStack> make, double chance) {
        CHESTS.add(new Drop(table, make, chance));
    }

    public static void vault(Predicate<String> table, Supplier<ItemStack> make, double chance) {
        VAULTS.add(new Drop(table, make, chance));
    }

    /** Dropped when a player kills such a mob. */
    public static void mob(EntityType type, Supplier<ItemStack> make, double chance) {
        MOBS.add(new MobDrop(type, make, chance));
    }

    private static boolean roll(double chance) {
        return ThreadLocalRandom.current().nextDouble() < chance;
    }

    private static void add(List<ItemStack> loot, Supplier<ItemStack> make) {
        ItemStack item = make.get();
        if (item != null && !item.isEmpty()) loot.add(item);
    }

    @EventHandler(ignoreCancelled = true)
    public void onChest(LootGenerateEvent event) {
        String path = event.getLootTable().getKey().getKey();
        List<ItemStack> loot = event.getLoot();
        for (Drop drop : CHESTS) {
            if (drop.table().test(path) && roll(drop.chance())) add(loot, drop.make());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onVault(BlockDispenseLootEvent event) {
        LootTable table = event.getLootTable();
        if (table == null) return;
        String path = table.getKey().getKey();
        List<ItemStack> loot = new ArrayList<>(event.getDispensedLoot());
        int before = loot.size();
        for (Drop drop : VAULTS) {
            if (drop.table().test(path) && roll(drop.chance())) add(loot, drop.make());
        }
        if (loot.size() != before) event.setDispensedLoot(loot);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.getKiller() == null || RingBearer.isServant(mob) || Summons.isSummoned(mob)) return;
        for (MobDrop drop : MOBS) {
            if (drop.type() == mob.getType() && roll(drop.chance())) add(event.getDrops(), drop.make());
        }
    }
}
