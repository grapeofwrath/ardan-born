package dev.grapeofwrath.ardanborn.adornments;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.items.Effects;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import dev.grapeofwrath.ardanborn.items.Summons;
import dev.grapeofwrath.ardanborn.items.rings.RingBearer;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.ComplexEntityPart;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/// What the adornments do.
public final class AdornmentEffects implements Listener {
    private static final Set<PotionEffectType> LIFTED =
            Set.of(PotionEffectType.DARKNESS, PotionEffectType.BLINDNESS, PotionEffectType.WEAKNESS);
    private static final double SHADOW_REDUCTION = 0.25;
    private static final double DISCOUNT = 0.15;
    private static final double EMERALD_CHANCE = 0.25;
    private static final double ARROW_SPEED = 1.1;
    private static final double ARROW_CHANCE = 0.25;
    private static final float EXTRA_SATURATION = 0.5f;
    private static final double FOOD_CHANCE = 0.2;
    private static final Set<Material> COOKED = EnumSet.of(Material.COOKED_BEEF, Material.COOKED_PORKCHOP,
            Material.COOKED_CHICKEN, Material.COOKED_MUTTON, Material.COOKED_RABBIT, Material.COOKED_COD,
            Material.COOKED_SALMON, Material.BAKED_POTATO);
    private static final double HURT_REDUCTION = 0.15;
    private static final Set<EntityDamageEvent.DamageCause> UNSTOPPABLE = EnumSet.of(
            EntityDamageEvent.DamageCause.VOID, EntityDamageEvent.DamageCause.KILL,
            EntityDamageEvent.DamageCause.SUICIDE);
    private static final double NO_WEAR_CHANCE = 0.5;
    private static final double DEEP_MINING = 0.15;
    private static final double FASTER_HEALING = 0.5;
    private static final double SLOWER_HUNGER = 0.25;
    private static final double GREAT_FOE_BONUS = 0.25;
    private static final Set<EntityType> GREAT_FOES = EnumSet.of(EntityType.WITHER, EntityType.ENDER_DRAGON,
            EntityType.WARDEN, EntityType.ELDER_GUARDIAN, EntityType.RAVAGER);
    /// Water movement efficiency: Depth Strider III is 1.
    private static final double SWIM = 0.3;
    /// Respiration levels: one level makes the breath last twice as long.
    private static final double BREATH = 1;
    private static final double SHORTER_BURNING = 0.5;
    private static final double LESS_FIRE = 0.25;
    private static final Set<EntityDamageEvent.DamageCause> FIRE = EnumSet.of(EntityDamageEvent.DamageCause.FIRE,
            EntityDamageEvent.DamageCause.FIRE_TICK, EntityDamageEvent.DamageCause.LAVA,
            EntityDamageEvent.DamageCause.HOT_FLOOR, EntityDamageEvent.DamageCause.CAMPFIRE);
    private static final double GIRDLE_RANGE = 16;
    private static final double WOUND_REDUCTION = 0.5;
    private static final double SERVANT_BONUS = 0.2;
    private static final double EXTRA_DROP_CHANCE = 0.1;
    private static final NamespacedKey DELVING_KEY = Keys.key("nauglamir_delving");
    private static final NamespacedKey SWIM_KEY = Keys.key("tuor_swim");
    private static final NamespacedKey BREATH_KEY = Keys.key("tuor_breath");
    private static final NamespacedKey BURNING_KEY = Keys.key("mithrandir_burning");

    private final Plugin plugin;
    /// While a shortened effect is being given, so that it isn't shortened again.
    private boolean shortening;

    AdornmentEffects(Plugin plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------ White Gem of Arwen

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEffect(EntityPotionEffectEvent event) {
        if (shortening || !(event.getEntity() instanceof Player player)) return;
        PotionEffect effect = event.getNewEffect();
        if (effect == null || effect.isInfinite() || effect.getDuration() < 2 || !LIFTED.contains(effect.getType())) return;
        if (event.getAction() != EntityPotionEffectEvent.Action.ADDED
                && event.getAction() != EntityPotionEffectEvent.Action.CHANGED) return;
        if (!Adornments.wears(player, Adornment.WHITE_GEM_OF_ARWEN)) return;
        event.setCancelled(true);
        shortening = true;
        try {
            player.addPotionEffect(effect.withDuration(effect.getDuration() / 2));
        } finally {
            shortening = false;
        }
    }

    /** What the Shadow a worn ring adds each second is multiplied by. */
    public static double ringShadow(Player player) {
        return Adornments.wears(player, Adornment.WHITE_GEM_OF_ARWEN)
                ? ItemPower.reduction(Adornment.WHITE_GEM_OF_ARWEN.id(), SHADOW_REDUCTION) : 1;
    }

    // ------------------------------------------------------------------ Emeralds of Girion

    /// Villagers work out special prices anew when a trade begins, and the offers are sent after this event.
    /// (Wandering traders don't, so they give no discount.)
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrade(InventoryOpenEvent event) {
        if (!(event.getInventory() instanceof MerchantInventory trade)
                || !(trade.getMerchant() instanceof Villager villager)
                || !(event.getPlayer() instanceof Player player)
                || !Adornments.wears(player, Adornment.EMERALDS_OF_GIRION)) return;
        double discount = 1 - ItemPower.reduction(Adornment.EMERALDS_OF_GIRION.id(), DISCOUNT);
        for (MerchantRecipe recipe : villager.getRecipes()) {
            ItemStack price = recipe.getAdjustedIngredient1();
            if (price == null) continue;
            recipe.setSpecialPrice(recipe.getSpecialPrice() - (int) Math.round(price.getAmount() * discount));
        }
    }

    /// So that the discount isn't saved with the villager.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onTradeEnd(InventoryCloseEvent event) {
        if (event.getInventory() instanceof MerchantInventory trade && trade.getMerchant() instanceof Villager villager
                && event.getPlayer() instanceof Player player && Adornments.wears(player, Adornment.EMERALDS_OF_GIRION)) {
            for (MerchantRecipe recipe : villager.getRecipes()) recipe.setSpecialPrice(0);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMine(BlockDropItemEvent event) {
        if (!Tag.EMERALD_ORES.isTagged(event.getBlockState().getType())
                || !Adornments.wears(event.getPlayer(), Adornment.EMERALDS_OF_GIRION)) return;
        for (Item drop : event.getItems()) {
            ItemStack stack = drop.getItemStack();
            if (stack.getType() != Material.EMERALD) continue; // Silk Touch drops the ore
            if (ItemPower.roll(Adornment.EMERALDS_OF_GIRION.id(), EMERALD_CHANCE)) {
                stack.add();
                drop.setItemStack(stack);
            }
            return;
        }
    }

    // ------------------------------------------------------------------ Quiver of Legolas

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getProjectile() instanceof AbstractArrow arrow)
                || !Adornments.wears(player, Adornment.QUIVER_OF_LEGOLAS)) return;
        arrow.setVelocity(arrow.getVelocity().multiply(ARROW_SPEED));
        // Arrows that cost nothing (Infinity, Multishot's extra arrows, creative) can't be picked up.
        if (player.getGameMode() == GameMode.CREATIVE
                || arrow.getPickupStatus() != AbstractArrow.PickupStatus.ALLOWED) return;
        if (!ItemPower.roll(Adornment.QUIVER_OF_LEGOLAS.id(), ARROW_CHANCE)) return;
        // Give it back, and leave nothing to pick up.
        ItemStack back = arrow.getItemStack().asOne();
        arrow.setPickupStatus(AbstractArrow.PickupStatus.CREATIVE_ONLY);
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) player.give(back);
        });
    }

    // ------------------------------------------------------------------ Sam's Pack

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        FoodProperties food = item.getData(DataComponentTypes.FOOD);
        if (food == null || CustomItems.isCustom(item) || !Adornments.wears(player, Adornment.SAMS_PACK)) return;
        ItemStack back = COOKED.contains(item.getType()) && player.getGameMode() != GameMode.CREATIVE
                && ItemPower.roll(Adornment.SAMS_PACK.id(), FOOD_CHANCE) ? item.asOne() : null;
        // Once it has been eaten.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || player.isDead()) return;
            player.setSaturation(Math.min(player.getFoodLevel(), player.getSaturation() + food.saturation() * EXTRA_SATURATION));
            if (back != null) player.give(back);
        });
    }

    // ------------------------------------------------------------------ Golden Belt of Boromir

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || UNSTOPPABLE.contains(event.getCause())) return;
        var max = player.getAttribute(Attribute.MAX_HEALTH);
        if (max == null || player.getHealth() >= max.getValue() / 2
                || !Adornments.wears(player, Adornment.BELT_OF_BOROMIR)) return;
        event.setDamage(event.getDamage() * ItemPower.reduction(Adornment.BELT_OF_BOROMIR.id(), HURT_REDUCTION));
    }

    // ------------------------------------------------------------------ Sheath-belt of Andúril

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWear(PlayerItemDamageEvent event) {
        if (Tag.ITEMS_SWORDS.isTagged(event.getItem().getType())
                && Adornments.wears(event.getPlayer(), Adornment.SHEATH_BELT_OF_ANDURIL)
                && ItemPower.roll(Adornment.SHEATH_BELT_OF_ANDURIL.id(), NO_WEAR_CHANCE)) event.setCancelled(true);
    }

    // ------------------------------------------------------------------ worn as attributes

    /// Nauglamír, the Cloak of Tuor and the Grey Cloak work through attributes, set once a second. The
    /// modifiers are transient, so they never outlast the server.
    void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) attributes(player);
        }, 20L, 20L);
    }

    private static void attributes(Player player) {
        boolean deep = player.getLocation().getY() < 0 && Adornments.wears(player, Adornment.NAUGLAMIR);
        Effects.scale(player, Attribute.BLOCK_BREAK_SPEED, DELVING_KEY,
                deep ? ItemPower.amount(Adornment.NAUGLAMIR.id(), DEEP_MINING) : 0);

        boolean tuor = Adornments.wears(player, Adornment.CLOAK_OF_TUOR);
        Effects.modifier(player, Attribute.WATER_MOVEMENT_EFFICIENCY, SWIM_KEY,
                tuor ? ItemPower.amount(Adornment.CLOAK_OF_TUOR.id(), SWIM) : 0, AttributeModifier.Operation.ADD_NUMBER);
        Effects.modifier(player, Attribute.OXYGEN_BONUS, BREATH_KEY,
                tuor ? ItemPower.amount(Adornment.CLOAK_OF_TUOR.id(), BREATH) : 0, AttributeModifier.Operation.ADD_NUMBER);

        boolean grey = Adornments.wears(player, Adornment.GREY_CLOAK_OF_MITHRANDIR);
        Effects.scale(player, Attribute.BURNING_TIME, BURNING_KEY,
                grey ? -(1 - ItemPower.reduction(Adornment.GREY_CLOAK_OF_MITHRANDIR.id(), SHORTER_BURNING)) : 0);
    }

    // ------------------------------------------------------------------ Elessar

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRegain(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        var reason = event.getRegainReason();
        if (reason != EntityRegainHealthEvent.RegainReason.SATIATED
                && reason != EntityRegainHealthEvent.RegainReason.REGEN) return;
        if (!Adornments.wears(player, Adornment.ELESSAR)) return;
        event.setAmount(event.getAmount() * ItemPower.bonus(Adornment.ELESSAR.id(), FASTER_HEALING));
    }

    // ------------------------------------------------------------------ Leaf-brooch of Lórien

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExhaustion(EntityExhaustionEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || !Adornments.wears(player, Adornment.LEAF_BROOCH_OF_LORIEN)) return;
        event.setExhaustion((float) (event.getExhaustion()
                * ItemPower.reduction(Adornment.LEAF_BROOCH_OF_LORIEN.id(), SLOWER_HUNGER)));
    }

    // ------------------------------------------------------------------ Black Arrow, Barrow-blade Sheath

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStrike(EntityDamageByEntityEvent event) {
        Entity target = event.getEntity() instanceof ComplexEntityPart part ? part.getParent() : event.getEntity();
        Player archer = Effects.archer(event);
        if (archer != null && GREAT_FOES.contains(target.getType())
                && Adornments.wears(archer, Adornment.BLACK_ARROW_OF_BARD)) {
            event.setDamage(event.getDamage() * ItemPower.bonus(Adornment.BLACK_ARROW_OF_BARD.id(), GREAT_FOE_BONUS));
        }
        Player by = archer != null ? archer : Effects.meleeAttacker(event);
        if (by != null && RingBearer.isServant(target) && Adornments.wears(by, Adornment.BARROW_BLADE_SHEATH)) {
            event.setDamage(event.getDamage() * ItemPower.bonus(Adornment.BARROW_BLADE_SHEATH.id(), SERVANT_BONUS));
        }
    }

    /** What the chance of a Morgul wound from a servant of the Enemy is multiplied by. */
    public static double servantWound(Player player) {
        return Adornments.wears(player, Adornment.BARROW_BLADE_SHEATH)
                ? ItemPower.reduction(Adornment.BARROW_BLADE_SHEATH.id(), WOUND_REDUCTION) : 1;
    }

    // ------------------------------------------------------------------ Grey Cloak of Mithrandir

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !FIRE.contains(event.getCause())
                || !Adornments.wears(player, Adornment.GREY_CLOAK_OF_MITHRANDIR)) return;
        event.setDamage(event.getDamage() * ItemPower.reduction(Adornment.GREY_CLOAK_OF_MITHRANDIR.id(), LESS_FIRE));
    }

    // ------------------------------------------------------------------ Girdle of Melian

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.NATURAL
                || !(event.getEntity() instanceof Enemy)) return;
        for (Player player : event.getLocation().getNearbyPlayers(GIRDLE_RANGE)) {
            if (Adornments.wears(player, Adornment.GIRDLE_OF_MELIAN)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ Burglar's Pouch

    /// After the other loot is added, so that a found relic is never doubled (custom items are left out).
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onKill(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        Player killer = mob.getKiller();
        if (killer == null || mob instanceof Player || RingBearer.isServant(mob) || Summons.isSummoned(mob)
                || !Adornments.wears(killer, Adornment.BURGLARS_POUCH)
                || !ItemPower.roll(Adornment.BURGLARS_POUCH.id(), EXTRA_DROP_CHANCE)) return;
        List<ItemStack> ordinary = new ArrayList<>();
        for (ItemStack drop : event.getDrops()) {
            if (drop != null && !drop.isEmpty() && !CustomItems.isCustom(drop) && drop.getMaxStackSize() > 1) {
                ordinary.add(drop);
            }
        }
        if (ordinary.isEmpty()) return;
        event.getDrops().add(ordinary.get(ThreadLocalRandom.current().nextInt(ordinary.size())).asOne());
    }
}
