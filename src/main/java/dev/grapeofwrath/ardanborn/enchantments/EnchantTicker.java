package dev.grapeofwrath.ardanborn.enchantments;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffectType;

/// The enchantments that hold while the item is held or worn: Deepdelver (tool), Bounding and Bulwark (leggings)
/// and Hardihood (any armor). Checked twice a second; the attribute modifiers are transient, so none can linger.
public final class EnchantTicker {
    private static final NamespacedKey DEEPDELVER = Keys.key("enchant_deepdelver");
    private static final NamespacedKey BULWARK = Keys.key("enchant_bulwark");
    private static final NamespacedKey HARDIHOOD = Keys.key("enchant_hardihood");
    private static final long PERIOD = 10;

    private EnchantTicker() {}

    public static void start(Plugin plugin) {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) tick(player);
        }, PERIOD, PERIOD);
    }

    /// Takes every modifier off, as the plugin stops.
    public static void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Effects.scale(player, Attribute.BLOCK_BREAK_SPEED, DEEPDELVER, 0);
            add(player, Attribute.KNOCKBACK_RESISTANCE, BULWARK, 0);
            add(player, Attribute.MAX_HEALTH, HARDIHOOD, 0);
        }
    }

    private static void tick(Player player) {
        int delver = CustomEnchant.DEEPDELVER.held(player);
        boolean deep = delver > 0 && player.getLocation().getY() < 0;
        Effects.scale(player, Attribute.BLOCK_BREAK_SPEED, DEEPDELVER, deep ? Math.min(0.10 * delver, 0.50) : 0);

        int bounding = CustomEnchant.BOUNDING.worn(player);
        if (bounding > 0 && player.isSprinting()) {
            Powers.effect(player, PotionEffectType.JUMP_BOOST, (int) PERIOD + 5, Math.min(bounding, 3) - 1);
        }

        int bulwark = CustomEnchant.BULWARK.worn(player);
        add(player, Attribute.KNOCKBACK_RESISTANCE, BULWARK, Math.min(0.10 * bulwark, 1.0));

        int hardihood = CustomEnchant.HARDIHOOD.worn(player);
        add(player, Attribute.MAX_HEALTH, HARDIHOOD, Math.min(hardihood, 20));
    }

    private static void add(Player player, Attribute attribute, NamespacedKey key, double amount) {
        Effects.modifier(player, attribute, key, amount, AttributeModifier.Operation.ADD_NUMBER);
    }
}
