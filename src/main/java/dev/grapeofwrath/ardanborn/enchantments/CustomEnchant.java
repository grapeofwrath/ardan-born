package dev.grapeofwrath.ardanborn.enchantments;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import net.kyori.adventure.key.Key;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/// The Loremaster's enchantments. Each is a real enchantment, registered at bootstrap ([EnchantRegistration]), so
/// it shows in tooltips and goes through anvils, books and grindstones as any other. None is in a vanilla tag, so
/// only a Loremaster's table gives them out ([dev.grapeofwrath.ardanborn.heritage.LoremasterTable]).
///
/// Every effect is worked out from the level with a cap, never looked up, so a level above the maximum (from a
/// moonlit anvil merge or a command) still does something sensible. The id is stored on items: never rename one.
public enum CustomEnchant {
    // Melee weapons
    THIRST("thirst", "Thirst", 3, 2, Fits.MELEE),
    FELL_BLOW("fell_blow", "Fell Blow", 3, 3, Fits.MELEE),
    GIANT_SLAYER("giant_slayer", "Giant-slayer", 5, 5, Fits.MELEE),
    TRIPPING("tripping", "Tripping", 3, 3, Fits.MELEE),
    PLUNDER("plunder", "Plunder", 3, 2, Fits.MELEE),
    WAYLAY("waylay", "Waylay", 5, 3, Fits.SWORDS),
    // Bows and crossbows
    FAR_FLIGHT("far_flight", "Far-flight", 3, 5, Fits.RANGED),
    SPLINTERING("splintering", "Splintering", 3, 2, Fits.RANGED),
    PINNING("pinning", "Pinning", 3, 3, Fits.RANGED),
    RICOCHET("ricochet", "Ricochet", 3, 3, Fits.RANGED),
    STEADY_HAND("steady_hand", "Steady Hand", 3, 5, Fits.BOW),
    // Tridents
    HARPOON("harpoon", "Harpoon", 2, 3, Fits.TRIDENT),
    SKEWER("skewer", "Skewer", 4, 3, Fits.TRIDENT),
    DEEP_DRAG("deep_drag", "Deep-drag", 3, 3, Fits.TRIDENT),
    PEARL_DIVER("pearl_diver", "Pearl-diver", 3, 5, Fits.TRIDENT),
    TIDEGATE("tidegate", "Tidegate", 3, 2, Fits.TRIDENT),
    // Tools
    DEEPDELVER("deepdelver", "Deepdelver", 3, 5, Fits.MINING),
    LORE_GATHERING("lore_gathering", "Lore-gathering", 3, 3, Fits.MINING),
    READY_HAND("ready_hand", "Ready Hand", 1, 2, Fits.MINING),
    GRAVEL_WARD("gravel_ward", "Gravel-ward", 1, 3, Fits.DIGGING),
    COLLIER("collier", "Collier", 3, 5, Fits.AXES),
    // Armor
    WATCHFUL("watchful", "Watchful", 2, 3, Fits.HEAD),
    IRON_WILL("iron_will", "Iron Will", 3, 2, Fits.HEAD),
    UNNOTICED("unnoticed", "Unnoticed", 3, 3, Fits.HEAD),
    REFLEX("reflex", "Reflex", 3, 2, Fits.CHEST),
    RIPOSTE("riposte", "Riposte", 3, 3, Fits.CHEST),
    LIFEBOND("lifebond", "Lifebond", 3, 2, Fits.CHEST),
    ENDURING_STRIDE("enduring_stride", "Enduring Stride", 3, 5, Fits.LEGS),
    BOUNDING("bounding", "Bounding", 2, 3, Fits.LEGS),
    BULWARK("bulwark", "Bulwark", 4, 5, Fits.LEGS),
    CINDERWALK("cinderwalk", "Cinderwalk", 2, 2, Fits.FEET),
    SWIFTCLIMB("swiftclimb", "Swiftclimb", 3, 5, Fits.FEET),
    STOMP("stomp", "Stomp", 3, 3, Fits.FEET),
    HARDIHOOD("hardihood", "Hardihood", 3, 2, Fits.ARMOR);

    /// What an enchantment can go on, and where it is worn or held.
    public enum Fits { MELEE, SWORDS, RANGED, BOW, TRIDENT, MINING, DIGGING, AXES, HEAD, CHEST, LEGS, FEET, ARMOR }

    private static final EquipmentSlot[] ARMOR_SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final String id;
    private final String title;
    private final int maxLevel;
    private final int weight;
    private final Fits fits;
    private @Nullable Enchantment resolved;

    CustomEnchant(String id, String title, int maxLevel, int weight, Fits fits) {
        this.id = id;
        this.title = title;
        this.maxLevel = maxLevel;
        this.weight = weight;
        this.fits = fits;
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public int weight() {
        return weight;
    }

    public Fits fits() {
        return fits;
    }

    public TypedKey<Enchantment> key() {
        return TypedKey.create(RegistryKey.ENCHANTMENT, Key.key(Keys.NAMESPACE, id));
    }

    /// The registered enchantment. Only after bootstrap.
    public Enchantment enchantment() {
        if (resolved == null) {
            resolved = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).getOrThrow(key());
        }
        return resolved;
    }

    /// Its level on an item, or 0. Also 0 when it is switched off in the config (`race-items.disabled`).
    public int on(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !ItemPower.enabled(id)) return 0;
        return item.getEnchantmentLevel(enchantment());
    }

    /// Its level on the item in the player's main hand.
    public int held(Player player) {
        return on(player.getInventory().getItemInMainHand());
    }

    /// Its level on the armor worn in its slot, or for [Fits#ARMOR] the levels of all four pieces together.
    public int worn(Player player) {
        var equipment = player.getEquipment();
        return switch (fits) {
            case HEAD -> on(equipment.getHelmet());
            case CHEST -> on(equipment.getChestplate());
            case LEGS -> on(equipment.getLeggings());
            case FEET -> on(equipment.getBoots());
            default -> {
                int total = 0;
                for (EquipmentSlot slot : ARMOR_SLOTS) total += on(equipment.getItem(slot));
                yield total;
            }
        };
    }

    public static Set<CustomEnchant> all() {
        return EnumSet.allOf(CustomEnchant.class);
    }

    public static Set<String> ids() {
        return Arrays.stream(values()).map(CustomEnchant::id).collect(Collectors.toSet());
    }

    public static @Nullable CustomEnchant of(Enchantment enchantment) {
        if (!enchantment.getKey().getNamespace().equals(Keys.NAMESPACE)) return null;
        for (CustomEnchant each : values()) {
            if (each.id.equals(enchantment.getKey().getKey())) return each;
        }
        return null;
    }
}
