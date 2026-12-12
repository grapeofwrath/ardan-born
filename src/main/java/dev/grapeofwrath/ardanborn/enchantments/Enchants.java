package dev.grapeofwrath.ardanborn.enchantments;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

/// Sets the Loremaster's enchantments to work. They are registered earlier, at bootstrap ([EnchantRegistration]).
public final class Enchants {
    private static @Nullable Cinderwalk cinderwalk;

    private Enchants() {}

    public static void register(Plugin plugin) {
        var pm = Bukkit.getPluginManager();
        pm.registerEvents(new MeleeEnchants(), plugin);
        pm.registerEvents(new RangedEnchants(), plugin);
        pm.registerEvents(new ToolEnchants(), plugin);
        pm.registerEvents(new ArmorEnchants(), plugin);
        pm.registerEvents(new TridentEnchants(), plugin);
        cinderwalk = new Cinderwalk();
        pm.registerEvents(cinderwalk, plugin);
        cinderwalk.start(plugin);
        EnchantTicker.start(plugin);
    }

    public static void shutdown() {
        if (cinderwalk != null) cinderwalk.shutdown();
        EnchantTicker.shutdown();
    }
}
