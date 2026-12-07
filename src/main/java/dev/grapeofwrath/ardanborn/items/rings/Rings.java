package dev.grapeofwrath.ardanborn.items.rings;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.heritage.MoonlitEnchantments;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.powers.fisherman.DeagolsLuck;
import dev.grapeofwrath.ardanborn.items.UniqueRelics;
import dev.grapeofwrath.ardanborn.weapons.ToolUpgrade;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.ItemLore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/// The Rings of Power as items: making them, and finding them in loot and in rivers. The unique rings (the
/// Three and the One) are kept unique by [UniqueRelics].
///
/// What the rings do when worn is in [RingBearer].
public final class Rings implements Listener {
    private static final NamespacedKey RING = Keys.key("ring");
    private static final String ID_PREFIX = "ring_";
    private static final double COMMON_CHANCE = 0.03;
    private static final double UNIQUE_CHANCE = 0.005;
    /// The dwarf-rings in mineshafts and the Nine in nether fortresses. Both are common, so the chance is lower.
    private static final double THEMED_CHANCE = 0.01;
    /// As Déagol found the One in the Anduin: a catch in a river may be a ring.
    private static final double RIVER_CHANCE = 0.001;

    private static final Component CRUMBLED =
            Component.text("The ring is gone, as a shadow in the dusk…", NamedTextColor.DARK_GRAY)
                    .decoration(TextDecoration.ITALIC, true);

    public static void registerAll(Plugin plugin) {
        UniqueRelics.register(plugin);
        UniqueRelics.addKind(item -> {
            RingType type = typeOf(item);
            return type != null && type.unique() ? type.id() : null;
        }, CRUMBLED);
        UniqueRelics.addDamageRule(RingType.ONE.id(), Rings::intoTheFire);
        Bukkit.getPluginManager().registerEvents(new Rings(), plugin);
        RingBearer bearer = new RingBearer();
        Bukkit.getPluginManager().registerEvents(bearer, plugin);
        bearer.start(plugin);
    }

    // ------------------------------------------------------------------ items

    /// A new ring. Unique rings get the current generation and are recorded as existing.
    public static ItemStack create(RingType type) {
        ItemStack item = ItemStack.of(type.look());
        item.setData(DataComponentTypes.ITEM_NAME, Component.text(type.displayName(), type.color()));
        item.setData(DataComponentTypes.RARITY, ItemRarity.EPIC);
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        item.setData(DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData().addString(ID_PREFIX + type.id()).build());
        ItemLore.Builder lore = ItemLore.lore()
                .addLine(Component.text(type.flavor(), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, true))
                .addLine(Component.empty());
        for (String line : type.powers()) lore.addLine(ToolUpgrade.lore(line, NamedTextColor.BLUE));
        lore.addLine(Component.empty())
                .addLine(ToolUpgrade.lore("Hold it in your off-hand and", NamedTextColor.DARK_PURPLE))
                .addLine(ToolUpgrade.lore("right-click to put it on.", NamedTextColor.DARK_PURPLE))
                .addLine(ToolUpgrade.lore("While it is worn the Shadow grows.", NamedTextColor.DARK_PURPLE));
        item.setData(DataComponentTypes.LORE, lore.build());
        item.editPersistentDataContainer(pdc -> pdc.set(RING, PersistentDataType.STRING, type.id()));
        CustomItems.tag(item, ID_PREFIX + type.id());
        if (type.unique()) UniqueRelics.stamp(type.id(), item);
        return item;
    }

    /** The ring an item is, or null. A stale copy of a unique ring still counts here; see [#isStale]. */
    public static @Nullable RingType typeOf(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return null;
        return RingType.byId(item.getPersistentDataContainer().get(RING, PersistentDataType.STRING));
    }

    /// A copy of a unique ring from an older generation: the ring was lost and can be found again, so this
    /// one must go.
    public static boolean isStale(@Nullable ItemStack item) {
        return UniqueRelics.isStale(item);
    }

    /** `/ardanborn give` ids: `ring_<type>`. Giving a unique ring makes it the current one. */
    public static Map<String, Supplier<ItemStack>> giveableItems() {
        Map<String, Supplier<ItemStack>> items = new LinkedHashMap<>();
        for (RingType type : RingType.values()) items.put(ID_PREFIX + type.id(), () -> create(type));
        return items;
    }

    /// The ring is gone: it can be found again, and any copy still around is now stale.
    public static void release(RingType type) {
        if (type.unique()) UniqueRelics.release(type.id());
    }

    /// Admin: send a unique ring back into the loot pool. Any copy still around crumbles when next seen.
    public static boolean releaseByCommand(RingType type) {
        if (!type.unique()) return false;
        UniqueRelics.releaseNow(type.id());
        return true;
    }

    static void crumbleMessage(Player player) {
        player.sendMessage(CRUMBLED);
    }

    // ------------------------------------------------------------------ finding rings

    /// Which rings a chest can hold. Unique rings come only from the deep and dreadful places.
    private static List<RingType> ringsFor(String table) {
        if (table.startsWith("chests/ancient_city") || table.startsWith("chests/stronghold")
                || table.startsWith("chests/bastion")) return List.of(RingType.values());
        if (table.equals("chests/abandoned_mineshaft")) return List.of(RingType.SEVEN);
        if (table.equals("chests/nether_bridge")) return List.of(RingType.NINE);
        return List.of();
    }

    @EventHandler(ignoreCancelled = true)
    public void onLoot(LootGenerateEvent event) {
        String table = event.getLootTable().getKey().getKey();
        List<RingType> rings = ringsFor(table);
        if (rings.isEmpty()) return;
        boolean themed = rings.size() == 1;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (RingType type : rings) {
            if (type.unique()) {
                if (UniqueRelics.exists(type.id()) || random.nextDouble() >= UNIQUE_CHANCE) continue;
            } else if (random.nextDouble() >= (themed ? THEMED_CHANCE : COMMON_CHANCE)) {
                continue;
            }
            event.getLoot().add(create(type));
        }
    }

    /// A catch in open water in a river may be a ring instead: any of the common rings, or a unique ring
    /// that is lost.
    @EventHandler(ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        if (!(event.getCaught() instanceof Item caught)) return;
        if (MoonlitEnchantments.isAboveMax(caught.getItemStack())) return; // a Fisherman's moonlit book stays
        FishHook hook = event.getHook();
        if (!hook.isInOpenWater()) return;
        String biome = hook.getLocation().getBlock().getBiome().getKey().getKey();
        if (!biome.endsWith("river")) return;
        // A Fisherman has Déagol's luck, who found the One Ring in the Anduin.
        double chance = RIVER_CHANCE * (PlayerHeritage.has(event.getPlayer(), DeagolsLuck.ID) ? DeagolsLuck.RING_FACTOR : 1);
        if (ThreadLocalRandom.current().nextDouble() >= chance) return;
        List<RingType> free = new ArrayList<>();
        for (RingType type : RingType.values()) {
            if (!type.unique() || !UniqueRelics.exists(type.id())) free.add(type);
        }
        caught.setItemStack(create(free.get(ThreadLocalRandom.current().nextInt(free.size()))));
    }

    // ------------------------------------------------------------------ the fires of the Nether

    /// The One Ring can be unmade in the Nether's lava, where it was made. That is Mount Doom. Every other harm
    /// it shrugs off, like the other unique relics.
    private static boolean intoTheFire(Item item, EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.LAVA
                || item.getWorld().getEnvironment() != World.Environment.NETHER) return false;
        event.setCancelled(true);
        if (item.getThrower() != null) mountDoom(item);
        else unbidden(item);
        return true;
    }

    /// The One Ring fell into the fire with no hand to cast it, as from one who died there. Half the time it is
    /// simply lost; else it is unmade, but without reward, and the Shadow does not pass. Either way it may be
    /// found again.
    private static void unbidden(Item item) {
        release(RingType.ONE);
        item.remove();
        if (ThreadLocalRandom.current().nextBoolean()) return;
        item.getWorld().spawnParticle(Particle.LAVA, item.getLocation(), 40, 0.5, 0.5, 0.5, 0);
        item.getWorld().playSound(item.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.6f);
        Bukkit.broadcast(Component.text(
                "The One Ring is consumed in the fire, yet no hand cast it in, and the Shadow does not pass.",
                RingType.ONE.color()));
    }

    private static void mountDoom(Item item) {
        item.getWorld().spawnParticle(Particle.LAVA, item.getLocation(), 40, 0.5, 0.5, 0.5, 0);
        item.getWorld().playSound(item.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.6f);
        // Released first, so the removal below isn't counted as losing the ring.
        release(RingType.ONE);
        item.remove();
        Bukkit.broadcast(Component.text("The One Ring is unmade in the fire, and the Shadow is passed away.",
                RingType.ONE.color()));
        for (Player player : Bukkit.getOnlinePlayers()) RingBearer.setShadow(player, 0);
        if (item.getThrower() != null) {
            Player destroyer = Bukkit.getPlayer(item.getThrower());
            if (destroyer != null) destroyer.giveExp(1395); // levels 0 → 30
        }
    }
}
