package dev.grapeofwrath.ardanborn.heritage.powers.fisherman;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import dev.grapeofwrath.ardanborn.items.lore.LoreItems;
import dev.grapeofwrath.ardanborn.items.lore.NoteInABottle;
import org.bukkit.Material;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/// Fisherman: it was a fisherman, Déagol, who drew the One Ring out of the Anduin.
///
/// Here: half the junk comes back as fish, and in open water some fish are something of the water instead
/// (and in the sea, now and then, a Note in a Bottle). Treasure twice as often is rolled with the Rune of
/// Ulmo in RuneEffects, and rings from rivers three times as often in Rings. Runs first of the fishing
/// handlers, so the Rune of Anor cooks what this brings up.
public final class DeagolsLuck extends BasePower {
    public static final String ID = "deagols_luck";
    /// How much likelier a ring is out of a river.
    public static final int RING_FACTOR = 3;
    private static final double JUNK_TO_FISH = 0.5;
    private static final double EXTRA_CHANCE = 0.15;
    private static final double NOTE_CHANCE = 0.03;

    /// Vanilla's fishing junk. A fishing rod is junk only if it's unenchanted (else it's treasure).
    private static final Set<Material> JUNK = EnumSet.of(Material.LILY_PAD, Material.LEATHER_BOOTS,
            Material.LEATHER, Material.BONE, Material.POTION, Material.STRING, Material.FISHING_ROD, Material.BOWL,
            Material.STICK, Material.INK_SAC, Material.TRIPWIRE_HOOK, Material.ROTTEN_FLESH, Material.BAMBOO);
    private static final Set<Material> FISH =
            EnumSet.of(Material.COD, Material.SALMON, Material.TROPICAL_FISH, Material.PUFFERFISH);

    private record Extra(Material type, int max, int weight) {}

    // None of these are in vanilla's fishing loot.
    private static final List<Extra> RIVER = List.of(
            new Extra(Material.CLAY_BALL, 3, 40), new Extra(Material.GOLD_NUGGET, 3, 30),
            new Extra(Material.FLINT, 2, 30));
    private static final List<Extra> OCEAN = List.of(
            new Extra(Material.PRISMARINE_SHARD, 2, 25), new Extra(Material.PRISMARINE_CRYSTALS, 2, 20),
            new Extra(Material.SEA_PICKLE, 2, 20), new Extra(Material.KELP, 3, 25),
            new Extra(Material.SPONGE, 1, 8), new Extra(Material.HEART_OF_THE_SEA, 1, 2));
    private static final List<Extra> SWAMP = List.of(
            new Extra(Material.SLIME_BALL, 2, 40), new Extra(Material.MANGROVE_PROPAGULE, 1, 30),
            new Extra(Material.GLOW_INK_SAC, 1, 30));

    public DeagolsLuck() {
        super(ID, "Déagol's Luck",
                "It was a fisherman who drew the One Ring out of the Anduin. In open water 15% of your catches are something of the water where your hook lies. Treasure comes up twice as often, half the junk returns as fish, and rings come out of the rivers three times as often. In the open sea, 3% of your catches are a Note in a Bottle.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerFishEvent.class, EventPriority.LOWEST, true, PlayerFishEvent::getPlayer, (_, e) -> {
            if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(e.getCaught() instanceof Item caught)) return;
            ThreadLocalRandom random = ThreadLocalRandom.current();
            ItemStack catchStack = caught.getItemStack();
            if (isJunk(catchStack) && random.nextDouble() < JUNK_TO_FISH) {
                catchStack = ItemStack.of(fish(random));
                caught.setItemStack(catchStack);
            }
            FishHook hook = e.getHook();
            if (!hook.isInOpenWater() || !FISH.contains(catchStack.getType())) return;
            String biome = hook.getLocation().getBlock().getBiome().getKey().getKey();
            if (biome.contains("ocean") && ItemPower.enabled(NoteInABottle.ID) && random.nextDouble() < NOTE_CHANCE) {
                caught.setItemStack(LoreItems.create(NoteInABottle.ID));
                return;
            }
            List<Extra> extras = biome.contains("river") ? RIVER
                    : biome.contains("ocean") ? OCEAN
                    : biome.contains("swamp") ? SWAMP
                    : null;
            if (extras == null || random.nextDouble() >= EXTRA_CHANCE) return;
            Extra extra = pick(extras, random);
            caught.setItemStack(ItemStack.of(extra.type(), random.nextInt(1, extra.max() + 1)));
        });
    }

    private static boolean isJunk(ItemStack item) {
        if (!JUNK.contains(item.getType())) return false;
        return item.getType() != Material.FISHING_ROD || item.getEnchantments().isEmpty();
    }

    /// As vanilla weighs its fish: cod 60, salmon 25, pufferfish 13, tropical fish 2.
    private static Material fish(ThreadLocalRandom random) {
        int roll = random.nextInt(100);
        if (roll < 60) return Material.COD;
        if (roll < 85) return Material.SALMON;
        if (roll < 98) return Material.PUFFERFISH;
        return Material.TROPICAL_FISH;
    }

    private static Extra pick(List<Extra> extras, ThreadLocalRandom random) {
        int total = extras.stream().mapToInt(Extra::weight).sum();
        int roll = random.nextInt(total);
        for (Extra extra : extras) {
            roll -= extra.weight();
            if (roll < 0) return extra;
        }
        return extras.getLast();
    }
}
