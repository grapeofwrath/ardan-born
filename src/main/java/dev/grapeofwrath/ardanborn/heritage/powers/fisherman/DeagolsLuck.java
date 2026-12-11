package dev.grapeofwrath.ardanborn.heritage.powers.fisherman;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.MoonSense;
import dev.grapeofwrath.ardanborn.heritage.MoonlitEnchantments;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.items.Notices;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import dev.grapeofwrath.ardanborn.items.lore.LoreItems;
import dev.grapeofwrath.ardanborn.items.lore.NoteInABottle;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/// Fisherman: it was a fisherman, Déagol, who drew the One Ring out of the Anduin.
///
/// Here: half the junk comes back as fish, and in open water some fish are something of the water instead
/// (and in the sea, now and then, a Note in a Bottle). Under a full moon some are enchanted books, and twice that
/// night, surely, a book holds an enchantment beyond its maximum: the chance rises with each catch without one. Treasure twice as often is rolled with the Rune of
/// Ulmo in RuneEffects, and rings from rivers three times as often in Rings. Runs first of the fishing
/// handlers, so the Rune of Anor cooks what this brings up.
public final class DeagolsLuck extends BasePower {
    public static final String ID = "deagols_luck";
    /// How much likelier a ring is out of a river.
    public static final int RING_FACTOR = 3;
    private static final double JUNK_TO_FISH = 0.5;
    private static final double EXTRA_CHANCE = 0.15;
    private static final double NOTE_CHANCE = 0.03;
    /// Under a full moon: how many fish catches are ordinary books.
    private static final double BOOK_CHANCE = 0.10;
    /// The chance of a moonlit book on the first fish catch, and how much it rises with each catch that brings
    /// none: sure by the 8th.
    private static final double MOONLIT_START = 0.10;
    private static final double MOONLIT_STEP = 0.9 / 7;
    /// Moonlit books a player may catch each full moon.
    public static final int BOOKS_PER_FULL_MOON = 2;
    /// Kept on the player, so relogging or a restart doesn't reset the count: the day of the full moon they last
    /// caught a moonlit book under, and how many that night.
    private static final NamespacedKey BOOK_DAY = Keys.key("moonlit_book_day");
    private static final NamespacedKey BOOK_COUNT = Keys.key("moonlit_book_count");
    /// Fish catches tonight since the last moonlit book; kept with the same night as the count.
    private static final NamespacedKey BOOK_MISSES = Keys.key("moonlit_book_misses");
    /// Set on the dropped item of a moonlit book, for Bright Fish of the South: such a catch may spend the bait.
    /// On the entity only, so the book itself carries nothing once picked up.
    private static final NamespacedKey MOONLIT_CATCH = Keys.key("moonlit_catch");
    /// How often a cod or salmon caught in warm seas is a tropical fish instead (vanilla gives about 2%).
    private static final double WARM_TROPICAL = 0.25;
    private static final double LUKEWARM_TROPICAL = 0.12;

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
                "It was a fisherman who drew the One Ring out of the Anduin. In open water 15% of your catches are something of the water where your hook lies. Treasure comes up twice as often, half the junk returns as fish, and rings come out of the rivers three times as often. In the warm seas 25% of the cod and salmon that come to your hook are tropical fish instead, and in the lukewarm seas 12%. In the open sea, 3% of your catches are a Note in a Bottle. And on the night of a full moon, beneath the open sky, the moon gives you two books ere dawn, each holding an enchantment of armor, of the trident or of the rod beyond its usual maximum by up to 5 levels; and the longer you fish without one, the nearer it draws. Of your other catches that night, 10% are enchanted books.");
    }

    @Override
    public void tick(Player p) {
        MoonSense.tellAtNightfall(p);
    }

    /** Whether a player has Déagol's Luck (the Fisherman class). */
    public static boolean isFisherman(Player player) {
        return PlayerHeritage.has(player, ID);
    }

    /** Moonlit books this player may still catch tonight. */
    public static int booksLeftTonight(Player p) {
        return Math.max(0, BOOKS_PER_FULL_MOON - caughtTonight(p));
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerFishEvent.class, EventPriority.LOWEST, true, PlayerFishEvent::getPlayer, (p, e) -> {
            if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(e.getCaught() instanceof Item caught)) return;
            ThreadLocalRandom random = ThreadLocalRandom.current();
            ItemStack catchStack = caught.getItemStack();
            FishHook hook = e.getHook();
            String biome = hook.getLocation().getBlock().getBiome().getKey().getKey();
            double tropical = tropicalChance(biome);
            if (isJunk(catchStack) && random.nextDouble() < JUNK_TO_FISH) {
                catchStack = ItemStack.of(fish(random, tropical));
                caught.setItemStack(catchStack);
            } else if ((catchStack.getType() == Material.COD || catchStack.getType() == Material.SALMON)
                    && random.nextDouble() < tropical) {
                catchStack = ItemStack.of(Material.TROPICAL_FISH, catchStack.getAmount());
                caught.setItemStack(catchStack);
            }
            if (!hook.isInOpenWater() || !FISH.contains(catchStack.getType())) return;
            if (MoonlitEnchantments.underFullMoon(p)) {
                if (booksLeftTonight(p) > 0) {
                    int misses = missesTonight(p);
                    if (random.nextDouble() < Math.min(1, MOONLIT_START + misses * MOONLIT_STEP)) {
                        caught.setItemStack(moonlitBook(random));
                        caught.getPersistentDataContainer().set(MOONLIT_CATCH, PersistentDataType.BOOLEAN, true);
                        onMoonlitBook(p, hook);
                        return;
                    }
                    setTonight(p, BOOK_MISSES, misses + 1);
                }
                if (random.nextDouble() < BOOK_CHANCE) {
                    caught.setItemStack(ordinaryBook(random));
                    return;
                }
            }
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

    /** Whether this caught item is a moonlit book, beyond its enchantment's maximum. */
    public static boolean isMoonlitCatch(Item caught) {
        return caught.getPersistentDataContainer().has(MOONLIT_CATCH, PersistentDataType.BOOLEAN);
    }

    /// The chance that a cod or salmon from these waters is a tropical fish instead: only the warm seas.
    private static double tropicalChance(String biome) {
        if (!biome.contains("ocean")) return 0;
        if (biome.contains("lukewarm")) return LUKEWARM_TROPICAL;
        return biome.contains("warm") ? WARM_TROPICAL : 0;
    }

    private static long today(Player p) {
        return p.getWorld().getFullTime() / 24000L;
    }

    private static int caughtTonight(Player p) {
        return tonight(p, BOOK_COUNT);
    }

    private static int missesTonight(Player p) {
        return tonight(p, BOOK_MISSES);
    }

    /// A count kept for tonight: 0 if it was last set on another day.
    private static int tonight(Player p, NamespacedKey key) {
        var pdc = p.getPersistentDataContainer();
        Long day = pdc.get(BOOK_DAY, PersistentDataType.LONG);
        if (day == null || day != today(p)) return 0;
        return pdc.getOrDefault(key, PersistentDataType.INTEGER, 0);
    }

    /// Sets a count for tonight. On a new night the other count starts again from 0.
    private static void setTonight(Player p, NamespacedKey key, int value) {
        var pdc = p.getPersistentDataContainer();
        Long day = pdc.get(BOOK_DAY, PersistentDataType.LONG);
        if (day == null || day != today(p)) {
            pdc.set(BOOK_DAY, PersistentDataType.LONG, today(p));
            pdc.set(BOOK_COUNT, PersistentDataType.INTEGER, 0);
            pdc.set(BOOK_MISSES, PersistentDataType.INTEGER, 0);
        }
        pdc.set(key, PersistentDataType.INTEGER, value);
    }

    /// Counts the book toward tonight's limit, and lightning falls on the bobber: only the effect, it burns
    /// nothing and harms no one.
    private static void onMoonlitBook(Player p, FishHook hook) {
        int caught = caughtTonight(p) + 1;
        setTonight(p, BOOK_COUNT, caught);
        setTonight(p, BOOK_MISSES, 0);
        int left = BOOKS_PER_FULL_MOON - caught;
        Notices.actionBar(p, Component.text(left > 0
                ? "The moon is upon the water. " + left + " more tonight."
                : "The moon has no more to give the water this night.", NamedTextColor.AQUA));
        hook.getWorld().strikeLightningEffect(hook.getLocation());
    }

    /// A book of one enchantment from the Fisherman's moonlit table, 1 to 5 levels above its maximum.
    private static ItemStack moonlitBook(ThreadLocalRandom random) {
        Enchantment chosen = MoonlitEnchantments.drawFisher(random);
        ItemStack book = ItemStack.of(Material.ENCHANTED_BOOK);
        book.editMeta(EnchantmentStorageMeta.class,
                meta -> meta.addStoredEnchant(chosen, MoonlitEnchantments.rollLevel(random, chosen), true));
        return book;
    }

    /// A book as vanilla fishing treasure makes them.
    private static ItemStack ordinaryBook(ThreadLocalRandom random) {
        return Bukkit.getItemFactory().enchantWithLevels(ItemStack.of(Material.BOOK), 30, true, random);
    }

    private static boolean isJunk(ItemStack item) {
        if (!JUNK.contains(item.getType())) return false;
        return item.getType() != Material.FISHING_ROD || item.getEnchantments().isEmpty();
    }

    /// As vanilla weighs its fish: cod 60, salmon 25, pufferfish 13, tropical fish 2; and in warm seas a cod or
    /// salmon may be a tropical fish instead.
    private static Material fish(ThreadLocalRandom random, double tropical) {
        int roll = random.nextInt(100);
        if (roll < 85 && random.nextDouble() < tropical) return Material.TROPICAL_FISH;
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
