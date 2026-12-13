package dev.grapeofwrath.ardanborn.weapons;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.items.ItemPower;
import dev.grapeofwrath.ardanborn.mounts.Riding;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/// The Bridle of Asfaloth, Glorfindel's horse that outran the Nazgûl to the Ford of Bruinen: a saddle that makes
/// the horse wearing it bear its rider through deep water, and not throw them. Under one of the Peredhil it is
/// also swifter and a better leaper.
public final class BridleOfAsfaloth extends RaceItem implements Listener {
    private static final NamespacedKey SPEED = Keys.key("bridle_of_asfaloth_speed");
    private static final NamespacedKey JUMP = Keys.key("bridle_of_asfaloth_jump");
    private static final double SPEED_BONUS = 0.15;
    private static final double JUMP_BONUS = 0.20;
    private static final NamespacedKey FORD = Keys.key("bridle_of_asfaloth_ford");
    private static final long CHECK_TICKS = 20;
    /// Added to the gravity of a ridden, bridled horse while its head is under water: from the
    /// usual 0.08 to -0.2, so it rises at about a block and a quarter a second. Gravity is an attribute the
    /// client knows, and a ridden horse is moved by its rider's client, which a velocity set here would not move.
    private static final double FORD_LIFT = -0.28;

    /// The horses now given the lift, so it is taken off again the moment one stops fording.
    private final Set<AbstractHorse> fording = new HashSet<>();

    public BridleOfAsfaloth() {
        super("bridle_of_asfaloth", "Bridle of Asfaloth", Template.of(RaceTemplate.EVENSTAR),
                PlayerHeritage.PEREDHIL, List.of(Material.SADDLE));
    }

    @Override
    protected List<String> flavor() {
        return List.of("Swift was Asfaloth, and the waters of Bruinen did not stay him.");
    }

    @Override
    protected List<String> lines() {
        return List.of("The horse that bears it is carried through deep water");
    }

    @Override
    protected List<String> ownLines() {
        return List.of("Peredhil: the horse runs and leaps the better");
    }

    public void start(Plugin plugin) {
        // Speed and jump: kept up to date on every horse a Peredhil rides, and taken off when the bridle is, or
        // when another rides it.
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                AbstractHorse mount = Riding.mount(player);
                if (mount == null) continue;
                boolean bridled = wears(mount) && own(player);
                set(mount, Attribute.MOVEMENT_SPEED, SPEED, bridled ? SPEED_BONUS : 0);
                set(mount, Attribute.JUMP_STRENGTH, JUMP, bridled ? JUMP_BONUS : 0);
            }
        }, CHECK_TICKS, CHECK_TICKS);
        // The ford: a ridden, bridled horse with its head under water is lighter than the water, and rises
        // until its head is clear; then the lift comes off, so it rides at the surface instead of taking flight.
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Set<AbstractHorse> now = new HashSet<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                AbstractHorse mount = Riding.mount(player);
                if (mount != null && mount.isUnderWater() && wears(mount)) now.add(mount);
            }
            for (AbstractHorse horse : fording) {
                if (!now.contains(horse)) lift(horse, false);
            }
            for (AbstractHorse horse : now) lift(horse, true);
            fording.clear();
            fording.addAll(now);
        }, 1L, 1L);
    }

    /// Puts the ford's lift on a horse's gravity, or takes it off.
    private static void lift(AbstractHorse horse, boolean on) {
        AttributeInstance gravity = horse.getAttribute(Attribute.GRAVITY);
        if (gravity == null) return;
        boolean present = gravity.getModifier(FORD) != null;
        if (on && !present) {
            gravity.addTransientModifier(new AttributeModifier(FORD, FORD_LIFT, AttributeModifier.Operation.ADD_NUMBER));
        } else if (!on && present) {
            gravity.removeModifier(FORD);
        }
    }

    /// The game throws a rider off a horse that goes under; not from a bridled one. Sneaking still
    /// gets off.
    @EventHandler(ignoreCancelled = true)
    public void onDismount(EntityDismountEvent event) {
        if (!(event.getEntity() instanceof Player rider) || !(event.getDismounted() instanceof AbstractHorse horse)) return;
        if (!event.isCancellable() || rider.isSneaking() || !horse.isInWater()) return;
        if (horse.isValid() && !rider.isDead() && wears(horse)) event.setCancelled(true);
    }

    private boolean wears(AbstractHorse horse) {
        return ItemPower.enabled(id) && horse.getEquipment() != null
                && is(horse.getEquipment().getItem(EquipmentSlot.SADDLE));
    }

    /// Adds, or for 0 removes, a transient modifier that scales the attribute.
    private static void set(AbstractHorse horse, Attribute attribute, NamespacedKey key, double amount) {
        AttributeInstance instance = horse.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier current = instance.getModifier(key);
        if (current == null ? amount == 0 : current.getAmount() == amount) return;
        if (current != null) instance.removeModifier(key);
        if (amount != 0) {
            instance.addTransientModifier(new AttributeModifier(key, amount, AttributeModifier.Operation.ADD_SCALAR));
        }
    }
}
