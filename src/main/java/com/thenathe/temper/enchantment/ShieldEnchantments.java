package com.thenathe.temper.enchantment;

import com.thenathe.temper.deeds.Deed;
import com.thenathe.temper.deeds.Deeds;
import com.thenathe.temper.mixin.ProjectileAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Reflect, Spikes and Brace on shields, and Cleaving's side of a fight against one. */
public final class ShieldEnchantments {
    private static final float SPIKES_DAMAGE_PER_LEVEL = 1.0F;
    private static final float BRACE_SHARE_PER_LEVEL = 0.2F;
    private static final float CLEAVING_SECONDS_PER_LEVEL = 1.0F;
    private static final double REFLECTED_SPEED = 0.7;
    private static final double REFLECTED_SPEED_PER_LEVEL = 0.15;

    private static boolean spikesAreHurting;

    /** An arrow that a shield with Reflect has just stopped, and that is about to bounce off it. */
    public interface BlockedArrow {
        void temper$setReflect(int level);
    }

    private ShieldEnchantments() {
    }

    /** A shield has just stopped some of a hit. It may have run out of durability doing so. */
    public static void onBlocked(ServerLevel level, LivingEntity defender, ItemStack shield, DamageSource source) {
        if (source.getDirectEntity() instanceof BlockedArrow arrow) {
            arrow.temper$setReflect(CustomEnchantments.level(shield, CustomEnchantments.REFLECT));
        }
        int spikes = CustomEnchantments.level(shield, CustomEnchantments.SPIKES);
        // Thorns are no melee attack, and two spiked shields would otherwise answer each other for ever.
        if (spikes > 0 && !source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypes.THORNS)
                && source.getDirectEntity() instanceof LivingEntity attacker && attacker != defender) {
            boolean before = spikesAreHurting;
            spikesAreHurting = true;
            try {
                attacker.hurtServer(level, level.damageSources().thorns(defender), spikes * SPIKES_DAMAGE_PER_LEVEL);
            } finally {
                spikesAreHurting = before;
            }
        }
        Deeds.report(Deed.BLOCK, shield, 1, defender);
    }

    /** Whether the harm being done comes from a shield, though the game takes it for that of Thorns. */
    public static boolean areSpikesHurting() {
        return spikesAreHurting;
    }

    /** How long an attack that disables shields does so with this weapon. One that doesn't, still doesn't. */
    public static float disablesFor(float seconds, ItemStack weapon) {
        return seconds > 0 ? seconds + CustomEnchantments.level(weapon, CustomEnchantments.CLEAVING) * CLEAVING_SECONDS_PER_LEVEL : seconds;
    }

    public static float disabledFor(float seconds, ItemStack shield) {
        return seconds * braced(CustomEnchantments.level(shield, CustomEnchantments.BRACE));
    }

    static float braced(int level) {
        return Math.max(0, 1 - level * BRACE_SHARE_PER_LEVEL);
    }

    /** Sends a blocked arrow back to whoever shot it, or the way it came if they are gone. From here on it is the defender's shot. */
    public static void reflect(AbstractArrow arrow, Entity defender, int reflect) {
        Vec3 incoming = arrow.getDeltaMovement();
        double speed = incoming.length() * reflectedShare(reflect);
        Entity shooter = arrow.getOwner();
        boolean canAim = shooter != null && shooter != defender && shooter.isAlive() && shooter.level() == arrow.level();
        Vec3 direction = canAim
                ? aim(new Vec3(shooter.getX(), shooter.getY(0.5), shooter.getZ()).subtract(arrow.position()), speed, arrow.getGravity())
                : incoming.reverse();

        // Changing hands would let players pick up arrows that creatures shot.
        AbstractArrow.Pickup pickup = arrow.pickup;
        arrow.setOwner(defender);
        arrow.pickup = pickup;
        ((ProjectileAccessor) arrow).temper$setLeftOwner(false);
        arrow.shoot(direction.x, direction.y, direction.z, (float) speed, 0);
    }

    static double reflectedShare(int level) {
        return REFLECTED_SPEED + (level - 1) * REFLECTED_SPEED_PER_LEVEL;
    }

    /** The direction in which something this fast comes down on its target, or 45 degrees up if it can't get that far. */
    static Vec3 aim(Vec3 toTarget, double speed, double gravity) {
        double distance = toTarget.horizontalDistance();
        double rise = toTarget.y;
        for (int i = 0; i < 5; i++) {
            double horizontalSpeed = speed * distance / Math.sqrt(distance * distance + rise * rise);
            double ticks = distance / horizontalSpeed;
            rise = Math.min(toTarget.y + gravity * ticks * ticks / 2, Math.max(distance, toTarget.y));
        }
        return Double.isFinite(rise) ? new Vec3(toTarget.x, rise, toTarget.z) : toTarget;
    }
}
