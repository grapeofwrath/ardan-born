package dev.grapeofwrath.ardanborn.armor.effects;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.armor.ArmorTier;
import dev.grapeofwrath.ardanborn.armor.CustomArmor;
import dev.grapeofwrath.ardanborn.armor.SetEffect;
import dev.grapeofwrath.ardanborn.armor.sets.ArkenstoneSet;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.List;

/// Boots: walk on powder snow without sinking, and never freeze. Dwarves also fall the softer in deep,
/// unlit places, and on netherite move faster over natural stone.
///
/// Vanilla grants Snowtread, on server and client alike, only to boots that are `minecraft:leather_boots`
/// (freezing immunity via the `freeze_immune_wearables` tag). So that part needs no code: sets that use
/// it make those boots leather-based with diamond or netherite stats (see
/// [dev.grapeofwrath.ardanborn.armor.ArmorSet#baseMaterial]).
public final class SnowtreadEffect implements SetEffect, Listener {
    private static final NamespacedKey SPEED_KEY = Keys.key("mountain_stride_speed");
    private static final double STONE_SPEED_BONUS = 0.10;
    /// Dwarves in the deep: fall damage is multiplied by this.
    private static final double DEEP_FALL = 0.5;

    private static final String EFFECT_ID = "snowtread";

    @Override
    public String id() {
        return EFFECT_ID;
    }

    @Override
    public String name() {
        return "Snowtread";
    }

    @Override
    public List<Component> describe(ArmorTier tier) {
        return List.of(
                Component.text("You walk upon powder snow, nor ever freeze"),
                Component.text("Dwarves: in the deep you fall the softer"));
    }

    @Override
    public void tick(Player player, ArmorTier tier) {
        boolean dwarf = PlayerHeritage.is(player, PlayerHeritage.DWARF);
        boolean onStone = Tag.BASE_STONE_OVERWORLD.isTagged(
                player.getLocation().getBlock().getRelative(BlockFace.DOWN).getType());
        Effects.modifier(player, Attribute.MOVEMENT_SPEED, SPEED_KEY,
                dwarf && tier == ArmorTier.NETHERITE && onStone ? STONE_SPEED_BONUS : 0,
                AttributeModifier.Operation.ADD_SCALAR);
    }

    @Override
    public void onUnequip(Player player) {
        Effects.scale(player, Attribute.MOVEMENT_SPEED, SPEED_KEY, 0);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player player)) return;
        if (!ItemPower.enabled(EFFECT_ID)
                || CustomArmor.wornTier(player, EquipmentSlot.FEET, ArkenstoneSet.ID) == null) return;
        if (PlayerHeritage.is(player, PlayerHeritage.DWARF) && Powers.inTheDeep(player)) {
            event.setDamage(event.getDamage() * DEEP_FALL);
        }
    }
}
