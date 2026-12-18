package dev.grapeofwrath.ardanborn;

import dev.grapeofwrath.ardanborn.adornments.AdornmentPack;
import dev.grapeofwrath.ardanborn.adornments.Adornments;
import dev.grapeofwrath.ardanborn.afflictions.Athelas;
import dev.grapeofwrath.ardanborn.afflictions.MorgulWound;
import dev.grapeofwrath.ardanborn.armor.ArmorEffectManager;
import dev.grapeofwrath.ardanborn.armor.ArmorSets;
import dev.grapeofwrath.ardanborn.armor.ArmorSmithingListener;
import dev.grapeofwrath.ardanborn.armor.RecipeGuardListener;
import dev.grapeofwrath.ardanborn.items.GrindstoneGuard;
import dev.grapeofwrath.ardanborn.items.MoonlitAnvil;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import dev.grapeofwrath.ardanborn.items.rings.Rings;
import dev.grapeofwrath.ardanborn.items.Summons;
import dev.grapeofwrath.ardanborn.items.MoonClock;
import dev.grapeofwrath.ardanborn.items.lore.LoreItems;
import dev.grapeofwrath.ardanborn.mounts.Mearas;
import dev.grapeofwrath.ardanborn.mounts.Riding;
import dev.grapeofwrath.ardanborn.mounts.RohirrimDamage;

import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.HeritagePowers;
import dev.grapeofwrath.ardanborn.heritage.HeritageScreen;
import dev.grapeofwrath.ardanborn.heritage.JoinFlow;
import dev.grapeofwrath.ardanborn.heritage.MirrorOfGaladriel;
import dev.grapeofwrath.ardanborn.heritage.Heritages;
import dev.grapeofwrath.ardanborn.heritage.PlayerData;
import dev.grapeofwrath.ardanborn.heritage.PowerRegistry;
import dev.grapeofwrath.ardanborn.heritage.Protection;
import dev.grapeofwrath.ardanborn.heritage.powers.beastfriend.CallOfHuan;
import dev.grapeofwrath.ardanborn.heritage.powers.great_eagle.Bearer;
import dev.grapeofwrath.ardanborn.weapons.ToolUpgrades;
import dev.grapeofwrath.ardanborn.weapons.runes.Runes;
import dev.grapeofwrath.ardanborn.items.rings.RingBearer;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Set;

/// ArdanBorn: Tolkien heritages (ancestry, class and size) and their powers, race items, armor sets, rings and
/// adornments.
public final class ArdanBorn extends JavaPlugin {
    private ArmorEffectManager armorEffects;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Heritages.load(this);
        PlayerHeritage.loadConfig(getConfig(), getLogger());
        Bearer.loadConfig(getConfig(), getLogger());
        PlayerData.load(this);
        ItemPower.load(getConfig());
        Riding.register(this);
        RohirrimDamage.register(this);
        Mearas.register(this);
        ArmorSets.registerAll(this);
        armorEffects = new ArmorEffectManager(this);
        var pm = getServer().getPluginManager();
        pm.registerEvents(armorEffects, this);
        pm.registerEvents(new ArmorSmithingListener(), this);
        pm.registerEvents(new RecipeGuardListener(), this);
        pm.registerEvents(new MoonlitAnvil(), this);
        pm.registerEvents(new GrindstoneGuard(), this);
        ToolUpgrades.registerAll(this);
        dev.grapeofwrath.ardanborn.weapons.RaceItemsMenu.register(this);
        Runes.registerAll(this);
        Rings.registerAll(this);
        Summons.register(this);
        LoreItems.registerAll(this);
        dev.grapeofwrath.ardanborn.items.GoatHornSongs.register(this);
        MoonClock.register(this);
        Adornments.register(this);
        ItemPower.warnUnknown(itemIds(), getLogger());
        MorgulWound.register(this);
        dev.grapeofwrath.ardanborn.enchantments.Enchants.register(this);
        Athelas.register(this);
        armorEffects.start();

        AdornmentPack.load(this);
        dev.grapeofwrath.ardanborn.items.CustomModels.register(this);
        HeritageScreen.start(this);
        PowerRegistry.start(this, HeritagePowers.all());
        MirrorOfGaladriel.register(this);
        pm.registerEvents(new Protection(), this);
        pm.registerEvents(new JoinFlow(this), this);
        dev.grapeofwrath.ardanborn.items.CustomModels.updateRecipes();
    }

    private static Set<String> itemIds() {
        Set<String> ids = ArmorSets.effectIds();
        ids.addAll(ToolUpgrades.ids());
        ids.addAll(Adornments.ids());
        ids.addAll(LoreItems.ids());
        ids.add(dev.grapeofwrath.ardanborn.items.GoatHornSongs.ID);
        ids.addAll(dev.grapeofwrath.ardanborn.enchantments.CustomEnchant.ids());
        return ids;
    }

    /// `/ardanborn reload`: reads config.yml again and applies it without a restart. The heritage files in
    /// heritages/ are not reread. Online players' powers are worked out again, in case a layer or default changed.
    ///
    /// The file is parsed first: if it isn't valid YAML, nothing changes and the error is thrown, since Bukkit's
    /// own reloadConfig would quietly put every setting back to its default.
    public void reloadSettings() throws IOException, InvalidConfigurationException {
        saveDefaultConfig();
        new YamlConfiguration().load(new File(getDataFolder(), "config.yml"));
        reloadConfig();
        PlayerHeritage.loadConfig(getConfig(), getLogger());
        Bearer.loadConfig(getConfig(), getLogger());
        ItemPower.load(getConfig());
        ItemPower.warnUnknown(itemIds(), getLogger());
        RohirrimDamage.loadConfig(this);
        Mearas.loadConfig();
        MorgulWound.loadConfig(getConfig());
        RingBearer.loadConfig(this);
        Adornments.loadConfig();
        AdornmentPack.load(this);
        dev.grapeofwrath.ardanborn.items.CustomModels.load(this);
        MirrorOfGaladriel.updateRecipe();
        dev.grapeofwrath.ardanborn.items.CustomModels.updateRecipes();
        for (Player player : getServer().getOnlinePlayers()) {
            PowerRegistry.refresh(player);
            player.updateCommands();
        }
    }

    @Override
    public void onDisable() {
        if (armorEffects != null) armorEffects.shutdown();
        dev.grapeofwrath.ardanborn.enchantments.Enchants.shutdown();
        Mearas.shutdown();
        CallOfHuan.dismissAll();
        PowerRegistry.loseAll();
        PlayerData.saveNow();
        ArmorSets.unregisterAll();
    }
}
