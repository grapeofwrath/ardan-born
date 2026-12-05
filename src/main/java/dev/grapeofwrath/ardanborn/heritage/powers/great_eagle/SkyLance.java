package dev.grapeofwrath.ardanborn.heritage.powers.great_eagle;

import dev.grapeofwrath.ardanborn.armor.CustomItems;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.weapons.Aeglos;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/// Great Eagle: with a spear in hand, the swap-hands key drives a gliding Eagle on, as a lesser rocket would;
/// Aeglos further. No cooldown, but each thrust costs hunger. The spear's charge (right-click) is left as it is.
public final class SkyLance extends BasePower {
    public static final String ID = "sky_lance";
    /// Added along the look, in blocks per tick. A flight-1 rocket brings a glide to about 1.5.
    private static final double PUSH = 0.5;
    private static final double AEGLOS_PUSH = 1.0;
    /// No thrust drives a glide past this.
    private static final double MAX_SPEED = 2.0;
    /// 4 exhaustion is 1 hunger point.
    private static final float EXHAUSTION = 2f;

    public SkyLance() {
        super(ID, "Sky-lance",
                "The spear of an Eagle is a lance upon the wind. Press the swap-hands key with a spear in hand as you glide, and you are driven forward as by a lesser rocket, and further still if the spear is Aeglos; but every two thrusts cost you 1 hunger point.");
    }

    @Override
    public void hooks(Hooks hooks) {
        // The swap-hands key: a spear's jab at the open air never reaches the server, and right-click is the
        // spear's own charge. The swap is kept from happening only when it thrusts.
        hooks.on(PlayerSwapHandItemsEvent.class,
                e -> e.getPlayer().isGliding() ? e.getPlayer() : null,
                (p, e) -> {
                    ItemStack spear = p.getInventory().getItemInMainHand();
                    if (!isSpear(spear)) return;
                    e.setCancelled(true);
                    thrust(p, Aeglos.ID.equals(CustomItems.idOf(spear)));
                });
    }

    private static boolean isSpear(ItemStack item) {
        return item != null && Tag.ITEMS_SPEARS.isTagged(item.getType());
    }

    private static void thrust(Player p, boolean aeglos) {
        Vector look = p.getLocation().getDirection();
        Vector velocity = p.getVelocity().add(look.multiply(aeglos ? AEGLOS_PUSH : PUSH));
        if (velocity.length() > MAX_SPEED) velocity.normalize().multiply(MAX_SPEED);
        p.setVelocity(velocity);
        p.setExhaustion(p.getExhaustion() + EXHAUSTION);
        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 8, 0.3, 0.3, 0.3, 0.02);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_PHANTOM_FLAP, 0.7f, aeglos ? 1.4f : 1.1f);
    }
}
