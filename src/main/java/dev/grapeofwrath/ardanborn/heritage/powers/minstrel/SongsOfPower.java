package dev.grapeofwrath.ardanborn.heritage.powers.minstrel;

import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Notices;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.MusicInstrument;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Minstrel: the Music of the Ainur. */
public final class SongsOfPower extends BasePower {
    private static final long COOLDOWN_MS = 90_000;
    private static final double ALLY_RANGE = 24;
    /** Harmful effects the Song of Hope lifts. */
    private static final List<PotionEffectType> HOPE_CLEARS = List.of(
            PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.WEAKNESS,
            PotionEffectType.SLOWNESS, PotionEffectType.MINING_FATIGUE, PotionEffectType.HUNGER,
            PotionEffectType.BLINDNESS, PotionEffectType.DARKNESS);
    private final Cooldown cooldown = Cooldown.forPower("Songs of Power");

    public SongsOfPower() {
        super("songs_of_power", "Songs of Power",
                "Sound a Goat Horn, and the song that lies in its tune is heard by players within 24 blocks: from common horns rest, valor, seeking or the walking song; and from those of a screaming goat courage, gathering, hope or Lúthien's lullaby. After any song 90 seconds must pass before another.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerInteractEvent.class, PlayerInteractEvent::getPlayer, (p, e) -> {
            if (!Powers.isRightClick(e.getAction())) return;
            ItemStack horn = e.getItem();
            if (horn == null || horn.getType() != Material.GOAT_HORN) return;
            // Custom horns (the Horn of Gondor) have their own power.
            if (CustomItems.isCustom(horn)) return;
            MusicInstrument instrument = horn.getData(DataComponentTypes.INSTRUMENT);
            if (instrument == null) return;
            String tune = tuneOf(instrument);
            // A tune from a datapack or a future version: leave it to vanilla.
            if (tune == null) return;
            if (!cooldown.tryUse(p, COOLDOWN_MS)) return;
            String song = play(p, tune);
            if (song != null) Notices.actionBar(p, Component.text("♪ " + song, NamedTextColor.GOLD));
        });
    }

    /// The vanilla tune's name, e.g. "ponder_goat_horn", or null for any other instrument. Compares with the
    /// constants because `MusicInstrument`'s key methods are deprecated for removal.
    private static @Nullable String tuneOf(MusicInstrument instrument) {
        if (instrument.equals(MusicInstrument.PONDER_GOAT_HORN)) return "ponder_goat_horn";
        if (instrument.equals(MusicInstrument.SING_GOAT_HORN)) return "sing_goat_horn";
        if (instrument.equals(MusicInstrument.SEEK_GOAT_HORN)) return "seek_goat_horn";
        if (instrument.equals(MusicInstrument.FEEL_GOAT_HORN)) return "feel_goat_horn";
        if (instrument.equals(MusicInstrument.ADMIRE_GOAT_HORN)) return "admire_goat_horn";
        if (instrument.equals(MusicInstrument.CALL_GOAT_HORN)) return "call_goat_horn";
        if (instrument.equals(MusicInstrument.YEARN_GOAT_HORN)) return "yearn_goat_horn";
        if (instrument.equals(MusicInstrument.DREAM_GOAT_HORN)) return "dream_goat_horn";
        return null;
    }

    /** Plays the song for a horn's tune and returns its name. */
    private static @Nullable String play(Player p, String tune) {
        List<Player> allies = alliesOf(p);
        switch (tune) {
            case "ponder_goat_horn" -> {
                allies.forEach(a -> Powers.effect(a, PotionEffectType.REGENERATION, 240, 0));
                return "Song of Rest";
            }
            case "sing_goat_horn" -> {
                allies.forEach(a -> {
                    Powers.effect(a, PotionEffectType.SPEED, 400, 0);
                    Powers.effect(a, PotionEffectType.REGENERATION, 160, 0);
                });
                return "Song of Valor";
            }
            case "seek_goat_horn" -> {
                for (Entity near : p.getNearbyEntities(32, 16, 32)) {
                    if (near instanceof Monster m) Powers.effect(m, PotionEffectType.GLOWING, 200, 0);
                }
                return "Song of Seeking";
            }
            case "feel_goat_horn" -> {
                allies.forEach(a -> {
                    a.setFoodLevel(Math.min(20, a.getFoodLevel() + 3));
                    Powers.effect(a, PotionEffectType.SPEED, 600, 0);
                });
                return "The Walking Song";
            }
            case "admire_goat_horn" -> {
                allies.forEach(a -> {
                    Powers.effect(a, PotionEffectType.STRENGTH, 300, 0);
                    Powers.effect(a, PotionEffectType.RESISTANCE, 160, 0);
                });
                return "Song of Courage";
            }
            case "call_goat_horn" -> {
                allies.forEach(a -> {
                    Powers.effect(a, PotionEffectType.SPEED, 300, 1);
                    Powers.effect(a, PotionEffectType.JUMP_BOOST, 300, 0);
                });
                return "Gathering Call";
            }
            case "yearn_goat_horn" -> {
                allies.forEach(a -> {
                    HOPE_CLEARS.forEach(a::removePotionEffect);
                    Powers.effect(a, PotionEffectType.REGENERATION, 100, 0);
                });
                return "Song of Hope";
            }
            case "dream_goat_horn" -> {
                for (Entity near : p.getNearbyEntities(10, 5, 10)) {
                    if (!(near instanceof Monster m)) continue;
                    Powers.effect(m, PotionEffectType.SLOWNESS, 100, 3);
                    m.setTarget(null);
                }
                return "Lullaby of Lúthien";
            }
            default -> {
                return null;
            }
        }
    }

    /** You and every player within range. */
    private static List<Player> alliesOf(Player p) {
        List<Player> allies = new ArrayList<>();
        allies.add(p);
        for (Entity near : p.getNearbyEntities(ALLY_RANGE, ALLY_RANGE, ALLY_RANGE)) {
            if (near instanceof Player ally) allies.add(ally);
        }
        return allies;
    }
}
