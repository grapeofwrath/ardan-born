package dev.grapeofwrath.ardanborn.heritage.powers.rohirrim;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.PlayerHeritage;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityBreedEvent;

import java.util.List;

/** Rohirrim: breeders of the horses of the Mark, and of the Mearas. */
public final class BreederOfTheMark extends BasePower {
    public static final String ID = "breeder_of_the_mark";
    private static final int FOAL_AGE = -12_000; // 10 minutes, half the usual

    public BreederOfTheMark() {
        super(ID, "Breeder of the Mark",
                "The horses that you breed take after the better of their line: in speed, leap and health a foal is never less than the mean of its parents, and it grows in half the time. At times one is born of the Mearas.");
    }

    public static boolean has(Player player) {
        return PlayerHeritage.has(player, ID);
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.onActive(EntityBreedEvent.class, e -> e.getBreeder() instanceof Player p ? p : null, (_, e) -> {
            if (!(e.getEntity() instanceof AbstractHorse foal)) return;
            for (Attribute attribute : List.of(Attribute.MAX_HEALTH, Attribute.MOVEMENT_SPEED, Attribute.JUMP_STRENGTH)) {
                var own = foal.getAttribute(attribute);
                var mother = e.getMother().getAttribute(attribute);
                var father = e.getFather().getAttribute(attribute);
                if (own == null || mother == null || father == null) continue;
                own.setBaseValue(Math.max(own.getBaseValue(), (mother.getBaseValue() + father.getBaseValue()) / 2));
            }
            var health = foal.getAttribute(Attribute.MAX_HEALTH);
            if (health != null) foal.setHealth(health.getValue());
            foal.setAge(FOAL_AGE);
        });
    }
}
