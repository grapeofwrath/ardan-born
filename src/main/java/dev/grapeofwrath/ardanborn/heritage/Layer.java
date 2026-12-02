package dev.grapeofwrath.ardanborn.heritage;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/// The three parts of a player's heritage, in the order the hub shows them.
public enum Layer {
    ANCESTRY("Ancestry"),
    CLASS("Class"),
    SIZE("Size");

    private final String title;

    Layer(String title) {
        this.title = title;
    }

    /** The name used in files and commands: `ancestry`, `class`, `size`. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String title() {
        return title;
    }

    public static @Nullable Layer byId(String id) {
        for (Layer layer : values()) {
            if (layer.id().equalsIgnoreCase(id)) return layer;
        }
        return null;
    }
}
