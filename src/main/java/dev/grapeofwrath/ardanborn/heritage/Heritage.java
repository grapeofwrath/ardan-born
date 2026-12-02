package dev.grapeofwrath.ardanborn.heritage;

import org.bukkit.Material;

import java.util.List;

/// One choice in a layer, read from `plugins/ArdanBorn/heritages/<id>.yml`.
///
/// @param id         the file name without `.yml`, e.g. `great_eagle`
/// @param maxPlayers how many players may have it at once, or -1 for any number
public record Heritage(String id, Layer layer, String name, String description, Material icon, int order,
                     List<String> powers, boolean enabled, int maxPlayers) {
}
