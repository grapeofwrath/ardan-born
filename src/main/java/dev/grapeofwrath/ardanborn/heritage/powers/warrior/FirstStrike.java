package dev.grapeofwrath.ardanborn.heritage.powers.warrior;

import dev.grapeofwrath.ardanborn.Keys;
import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Mob;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/// Warrior: the first melee blow each Warrior lands on a mob deals 50% more damage. Arrows neither take nor spend it.
///
/// The Warriors who have struck a mob are kept on the mob itself (their UUIDs, comma-separated), so it lasts as long
/// as the mob does, through restarts, and needs no cleaning up when it dies.
public final class FirstStrike extends BasePower {
    private static final NamespacedKey STRUCK_BY = Keys.key("first_struck_by");
    private static final double BONUS = 1.5;
    /// Under the full moon (Night-watch).
    private static final double MOON_BONUS = 2.0;

    public FirstStrike() {
        super("first_strike", "First Strike",
                "Your first blow against any foe falls the hardest, and deals 50% more damage.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(EntityDamageByEntityEvent.class, Powers::meleeBy, (p, e) -> {
            if (!(e.getEntity() instanceof Mob mob)) return;
            PersistentDataContainer data = mob.getPersistentDataContainer();
            String struck = data.getOrDefault(STRUCK_BY, PersistentDataType.STRING, "");
            String me = p.getUniqueId().toString();
            if (struck.contains(me)) return;
            data.set(STRUCK_BY, PersistentDataType.STRING, struck.isEmpty() ? me : struck + "," + me);
            e.setDamage(e.getDamage() * (NightWatch.active(p) ? MOON_BONUS : BONUS));
        });
    }
}
