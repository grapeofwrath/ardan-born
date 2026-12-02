package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/// A player's heritage: one heritage in each layer that is on. What the rest of the plugin asks.
///
/// Heritages are matched by file name (`teleri` for `heritages/teleri.yml`), so renaming a heritage's
/// display name doesn't break anything.
public final class PlayerHeritage {
    public static final String TELERI = "teleri";
    public static final String DWARF = "dwarf";
    public static final String GREAT_EAGLE = "great_eagle";
    public static final String BEORNING = "beorning";
    public static final String NOLDOR = "noldor";
    public static final String SILVAN = "silvan";
    public static final String DUNEDAIN = "dunedain";
    public static final String PEREDHIL = "peredhil";
    public static final String HOBBIT = "hobbit";
    public static final String URUK_HAI = "uruk_hai";
    public static final String ROHIRRIM = "rohirrim";

    private static final EnumSet<Layer> ENABLED = EnumSet.allOf(Layer.class);
    private static final Map<Layer, String> DEFAULTS = new EnumMap<>(Layer.class);
    private static double cooldownMultiplier = 1.0;
    private static boolean mirrorRecipe = true;

    private PlayerHeritage() {}

    public static void loadConfig(FileConfiguration config, Logger log) {
        ENABLED.clear();
        DEFAULTS.clear();
        ConfigurationSection layers = config.getConfigurationSection("heritage.layers");
        for (Layer layer : Layer.values()) {
            ConfigurationSection section = layers == null ? null : layers.getConfigurationSection(layer.id());
            boolean enabled = section == null || section.getBoolean("enabled", true);
            if (enabled) ENABLED.add(layer);
            String fallback = layer == Layer.SIZE ? "normal_size" : "none";
            String value = section == null ? fallback : section.getString("default", fallback);
            if (value != null && !value.equalsIgnoreCase("none")) {
                Heritage heritage = Heritages.byId(value);
                if (heritage == null || heritage.layer() != layer || !heritage.enabled()) {
                    log.warning("heritage.layers." + layer.id() + ".default: no " + layer.id() + " named '" + value + "'");
                } else {
                    DEFAULTS.put(layer, heritage.id());
                }
            }
        }
        cooldownMultiplier = Math.clamp(config.getDouble("heritage.cooldown-multiplier", 1.0), 0.1, 10.0);
        mirrorRecipe = config.getBoolean("heritage.mirror-recipe", true);
    }

    public static boolean enabled(Layer layer) {
        return ENABLED.contains(layer);
    }

    public static Set<Layer> enabledLayers() {
        return EnumSet.copyOf(ENABLED);
    }

    public static @Nullable Heritage defaultOf(Layer layer) {
        return Heritages.byId(DEFAULTS.get(layer));
    }

    public static double cooldownMultiplier() {
        return cooldownMultiplier;
    }

    public static boolean mirrorRecipe() {
        return mirrorRecipe;
    }

    /// The heritage that counts for a layer: the player's own choice if it still exists, or else the layer's
    /// default; null if the layer is off or there's neither.
    public static @Nullable Heritage heritageOf(UUID player, Layer layer) {
        if (!enabled(layer)) return null;
        Heritage chosen = valid(PlayerData.chosen(player, layer), layer);
        return chosen != null ? chosen : defaultOf(layer);
    }

    /** The heritages that count for each layer that has one. */
    public static Map<Layer, Heritage> heritagesOf(UUID player) {
        Map<Layer, Heritage> heritages = new EnumMap<>(Layer.class);
        for (Layer layer : Layer.values()) {
            Heritage heritage = heritageOf(player, layer);
            if (heritage != null) heritages.put(layer, heritage);
        }
        return heritages;
    }

    /// The layers a player must still choose: on, with no default, and no choice that still exists.
    public static Set<Layer> missing(UUID player) {
        Set<Layer> missing = EnumSet.noneOf(Layer.class);
        for (Layer layer : Layer.values()) {
            if (enabled(layer) && valid(PlayerData.chosen(player, layer), layer) == null && defaultOf(layer) == null) {
                missing.add(layer);
            }
        }
        return missing;
    }

    /// Layers whose saved choice was removed or turned off since: chosen again for free.
    public static Set<Layer> lost(UUID player) {
        Set<Layer> lost = EnumSet.noneOf(Layer.class);
        for (Layer layer : Layer.values()) {
            String chosen = PlayerData.chosen(player, layer);
            if (enabled(layer) && chosen != null && valid(chosen, layer) == null) lost.add(layer);
        }
        return lost;
    }

    private static @Nullable Heritage valid(@Nullable String id, Layer layer) {
        Heritage heritage = Heritages.byId(id);
        return heritage != null && heritage.layer() == layer && heritage.enabled() ? heritage : null;
    }

    /** Whether the player's heritage includes this heritage, e.g. `is(player, PlayerHeritage.TELERI)`. */
    public static boolean is(Player player, String heritageId) {
        String id = heritageId.toLowerCase(Locale.ROOT);
        for (Heritage heritage : heritagesOf(player.getUniqueId()).values()) {
            if (heritage.id().equals(id)) return true;
        }
        return false;
    }

    /** Whether the player has a power, e.g. `has(player, "smiths_mark")`. */
    public static boolean has(Player player, String powerId) {
        return PowerRegistry.has(player, powerId);
    }
}
