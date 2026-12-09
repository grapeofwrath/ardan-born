package dev.grapeofwrath.ardanborn.heritage.powers.fisherman;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.DyeColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.TropicalFish.Pattern;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.TropicalFishBucketMeta;
import org.bukkit.potion.PotionEffectType;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/// Fisherman: the bright fish of the southern seas (clownfish among them). In the off-hand a tropical fish is
/// bait; eaten, it lets you swim and breathe as a fish; and with a water bucket in the off-hand, the tropical
/// fish you catch come up alive in it.
public final class BrightFishOfTheSouth extends BasePower {
    public static final String ID = "bright_fish_of_the_south";
    /// Lure II takes 10 seconds off the wait for a bite.
    private static final int BAIT_TICKS = 200;
    private static final int MEAL_TICKS = 600; // 30 seconds
    /// The bait is spent only on a moonlit book, and then only at this chance.
    private static final double BAIT_SPENT_CHANCE = 0.20;

    private record Variety(Pattern pattern, DyeColor body, DyeColor patternColor) {}

    /// The 22 named varieties of vanilla, clownfish (orange and white Kob) among them.
    private static final List<Variety> VARIETIES = List.of(
            new Variety(Pattern.STRIPEY, DyeColor.ORANGE, DyeColor.GRAY),
            new Variety(Pattern.FLOPPER, DyeColor.GRAY, DyeColor.GRAY),
            new Variety(Pattern.FLOPPER, DyeColor.GRAY, DyeColor.BLUE),
            new Variety(Pattern.CLAYFISH, DyeColor.WHITE, DyeColor.GRAY),
            new Variety(Pattern.SUNSTREAK, DyeColor.BLUE, DyeColor.GRAY),
            new Variety(Pattern.KOB, DyeColor.ORANGE, DyeColor.WHITE),
            new Variety(Pattern.SPOTTY, DyeColor.PINK, DyeColor.LIGHT_BLUE),
            new Variety(Pattern.BLOCKFISH, DyeColor.PURPLE, DyeColor.YELLOW),
            new Variety(Pattern.CLAYFISH, DyeColor.WHITE, DyeColor.RED),
            new Variety(Pattern.SPOTTY, DyeColor.WHITE, DyeColor.YELLOW),
            new Variety(Pattern.GLITTER, DyeColor.WHITE, DyeColor.GRAY),
            new Variety(Pattern.CLAYFISH, DyeColor.WHITE, DyeColor.ORANGE),
            new Variety(Pattern.DASHER, DyeColor.CYAN, DyeColor.PINK),
            new Variety(Pattern.BRINELY, DyeColor.LIME, DyeColor.LIGHT_BLUE),
            new Variety(Pattern.BETTY, DyeColor.RED, DyeColor.WHITE),
            new Variety(Pattern.SNOOPER, DyeColor.GRAY, DyeColor.RED),
            new Variety(Pattern.BLOCKFISH, DyeColor.RED, DyeColor.WHITE),
            new Variety(Pattern.FLOPPER, DyeColor.WHITE, DyeColor.YELLOW),
            new Variety(Pattern.KOB, DyeColor.RED, DyeColor.WHITE),
            new Variety(Pattern.SUNSTREAK, DyeColor.GRAY, DyeColor.WHITE),
            new Variety(Pattern.DASHER, DyeColor.CYAN, DyeColor.YELLOW),
            new Variety(Pattern.FLOPPER, DyeColor.YELLOW, DyeColor.YELLOW));

    public BrightFishOfTheSouth() {
        super(ID, "Bright Fish of the South",
                "The bright fish of the southern seas serve you well. Held in your off-hand they are bait, and fish bite much faster; and seldom is one spent, but only when the moon gives up a book beyond its maximum, and then at a chance of 20%. Eaten, they give Dolphin's Grace and Water Breathing for 30 seconds. And with a water bucket in your off-hand, those you catch come up alive within it.");
    }

    @Override
    public void hooks(Hooks hooks) {
        // Bait shortens the wait as it's cast.
        hooks.onActive(PlayerFishEvent.class, PlayerFishEvent::getPlayer, (p, e) -> {
            if (e.getState() != PlayerFishEvent.State.FISHING || !baited(p)) return;
            FishHook hook = e.getHook();
            hook.setWaitTime(Math.max(20, hook.getMinWaitTime() - BAIT_TICKS),
                    Math.max(40, hook.getMaxWaitTime() - BAIT_TICKS));
        });

        // Last of the fishing handlers, once the catch is settled.
        hooks.on(PlayerFishEvent.class, EventPriority.HIGH, true, PlayerFishEvent::getPlayer, (p, e) -> {
            if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
            ItemStack offHand = p.getInventory().getItemInOffHand();
            if (offHand.getType() == Material.TROPICAL_FISH) {
                if (p.getGameMode() != GameMode.CREATIVE && e.getCaught() instanceof Item caught
                        && DeagolsLuck.isMoonlitCatch(caught)
                        && ThreadLocalRandom.current().nextDouble() < BAIT_SPENT_CHANCE) {
                    offHand.subtract();
                }
                return;
            }
            if (offHand.getType() == Material.WATER_BUCKET && e.getCaught() instanceof Item caught
                    && caught.getItemStack().getType() == Material.TROPICAL_FISH) {
                caught.setItemStack(liveFish());
                if (p.getGameMode() != GameMode.CREATIVE) p.getInventory().setItemInOffHand(null); // it is the fish's bucket now
            }
        });

        hooks.onActive(PlayerItemConsumeEvent.class, PlayerItemConsumeEvent::getPlayer, (p, e) -> {
            if (e.getItem().getType() != Material.TROPICAL_FISH) return;
            Powers.effect(p, PotionEffectType.DOLPHINS_GRACE, MEAL_TICKS, 0);
            Powers.effect(p, PotionEffectType.WATER_BREATHING, MEAL_TICKS, 0);
        });
    }

    private static boolean baited(Player p) {
        return p.getInventory().getItemInOffHand().getType() == Material.TROPICAL_FISH;
    }

    private static ItemStack liveFish() {
        Variety variety = VARIETIES.get(ThreadLocalRandom.current().nextInt(VARIETIES.size()));
        ItemStack bucket = ItemStack.of(Material.TROPICAL_FISH_BUCKET);
        bucket.editMeta(TropicalFishBucketMeta.class, meta -> {
            meta.setPattern(variety.pattern());
            meta.setBodyColor(variety.body());
            meta.setPatternColor(variety.patternColor());
        });
        return bucket;
    }
}
