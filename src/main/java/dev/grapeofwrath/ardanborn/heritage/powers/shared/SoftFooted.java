package dev.grapeofwrath.ardanborn.heritage.powers.shared;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.GameEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockReceiveGameEvent;

import java.util.Set;

/** Hobbits and Silvan Elves: they go so lightly that they are seldom heard. The Boots of Beren give it to anyone. */
public final class SoftFooted extends BasePower {
    private static final Set<GameEvent> QUIET = Set.of(GameEvent.STEP, GameEvent.HIT_GROUND, GameEvent.EAT, GameEvent.DRINK);

    /// Whether the sculk is kept from hearing this sound of a soft-footed player.
    public static boolean muffles(GameEvent event) {
        return QUIET.contains(event);
    }

    public SoftFooted() {
        super("soft_footed", "Soft-footed",
                "So lightly do you go that the sculk does not hear you: not your walking, nor your landing, nor your eating or drinking.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(BlockReceiveGameEvent.class, e -> e.getEntity() instanceof Player p ? p : null, (_, e) -> {
            if (QUIET.contains(e.getEvent())) e.setCancelled(true);
        });
    }
}
