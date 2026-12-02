package dev.grapeofwrath.ardanborn.heritage.powers.loremaster;

import dev.grapeofwrath.ardanborn.heritage.BasePower;
import dev.grapeofwrath.ardanborn.heritage.Cooldown;
import dev.grapeofwrath.ardanborn.heritage.Hooks;
import dev.grapeofwrath.ardanborn.heritage.Powers;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** Loremaster: Gandalf's light. */
public final class LightOfTheStaff extends BasePower {
    private final Cooldown cooldown = Cooldown.forPower("Light of the Staff");

    public LightOfTheStaff() {
        super("light_of_the_staff", "Light of the Staff",
                "A Blaze Rod is your staff: right-click, and the shadow is driven back. Hostile creatures within 6 blocks take 3 hearts of damage and are thrown back and revealed; the undead take twice as much and are set alight. It may be done once in 15 seconds.");
    }

    @Override
    public void hooks(Hooks hooks) {
        hooks.on(PlayerInteractEvent.class,
                e -> e.getHand() == EquipmentSlot.HAND && Powers.isRightClick(e.getAction())
                        && e.getItem() != null && e.getItem().getType() == Material.BLAZE_ROD ? e.getPlayer() : null,
                (p, _) -> {
                    if (!cooldown.tryUse(p, 15_000)) return;
                    World world = p.getWorld();
                    world.spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 60, 2.5, 0.8, 2.5, 0.05);
                    world.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.4f);
                    for (Entity near : p.getNearbyEntities(6, 3, 6)) {
                        if (!(near instanceof Monster monster)) continue;
                        boolean undead = Powers.UNDEAD.contains(monster.getType());
                        // Magic, not a melee hit, so melee powers (Cleave, Wrath of the Noldor...) don't apply.
                        monster.damage(undead ? 12.0 : 6.0, DamageSource.builder(DamageType.INDIRECT_MAGIC)
                                .withCausingEntity(p).withDirectEntity(p).build());
                        Vector away = monster.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
                        if (away.lengthSquared() > 0) monster.setVelocity(away.normalize().multiply(1.2).setY(0.35));
                        Powers.effect(monster, PotionEffectType.GLOWING, 100, 0);
                        if (undead) monster.setFireTicks(80);
                    }
                });
    }
}
