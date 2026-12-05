package dev.grapeofwrath.ardanborn.heritage.powers.great_eagle;

import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/// Great Eagle: wings of their own.
///
/// Flight is allowed so the client reports a double jump, which is turned into gliding instead. Gliding is kept up
/// though no elytra is worn, until the Eagle lands.
public final class Winged extends BasePower {
    public static final String ID = "winged";

    public Winged() {
        super(ID, "Winged",
                "The Eagles need no wings of craft. Leap, and leap again in the air, and you glide upon the wind as with an elytra, and may wear a chestplate besides; but rockets lend you no speed.");
    }

    @Override
    public void tick(Player player) {
        if (survival(player) && !player.getAllowFlight()) player.setAllowFlight(true);
    }

    @Override
    public void gain(Player player) {
        if (survival(player)) player.setAllowFlight(true);
    }

    @Override
    public void lose(Player player) {
        if (!survival(player)) return;
        player.setFlying(false);
        player.setAllowFlight(false);
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerToggleFlightEvent.class, e -> survival(e.getPlayer()) ? e.getPlayer() : null, (p, e) -> {
            if (!e.isFlying()) return;
            e.setCancelled(true);
            if (p.isOnGround()) return;
            // Looking up as they leap again: the winds bear them up first, and they glide from there.
            if (!p.isGliding() && p.getLocation().getPitch() <= GiftOfTheWinds.LOOK_UP_PITCH
                    && GiftOfTheWinds.tryLift(p)) {
                p.setGliding(true);
                return;
            }
            p.setGliding(!p.isGliding());
        });
        // Vanilla ends a glide at once when no elytra is worn: keep it up until the ground.
        hooks.on(EntityToggleGlideEvent.class, EventPriority.NORMAL, false, Powers::self, (p, e) -> {
            if (!e.isGliding() && !p.isOnGround() && !p.isInWater() && !p.isInsideVehicle()) e.setCancelled(true);
        });
        // A rocket does nothing for wings of their own; with a real elytra on, it works as ever.
        hooks.onActive(PlayerElytraBoostEvent.class, PlayerElytraBoostEvent::getPlayer, (p, e) -> {
            if (!wearsGlider(p)) e.setCancelled(true);
        });
    }

    private static boolean survival(Player player) {
        GameMode mode = player.getGameMode();
        return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
    }

    private static boolean wearsGlider(Player player) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!player.canUseEquipmentSlot(slot)) continue;
            ItemStack item = player.getInventory().getItem(slot);
            if (item.hasData(DataComponentTypes.GLIDER)) return true;
        }
        return false;
    }
}
