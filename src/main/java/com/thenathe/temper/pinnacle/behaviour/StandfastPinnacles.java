package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidIds;

/** Armour that keeps its wearer where they are: against arrows, explosions and currents. */
public final class StandfastPinnacles {
    private StandfastPinnacles() {
    }

    private static boolean wears(Entity entity, ResourceKey<Enchantment> enchantment) {
        return entity instanceof LivingEntity wearer && !BehaviourPinnacles.equipped(wearer, enchantment).isEmpty();
    }

    /** Projectile Protection V, for what an arrow does by itself and for Punch on the bow. */
    public static boolean ignoresPushOf(LivingEntity entity, DamageSource source) {
        return source.getDirectEntity() != null && source.getDirectEntity().is(EntityTypeTags.ARROWS)
                && wears(entity, Enchantments.PROJECTILE_PROTECTION);
    }

    /**
     * Blast Protection V.
     *
     * @param isHarmful false for gusts of wind, such as wind charges and Wind Burst. Those are explosions to the game, but
     *         people use them to jump.
     */
    public static boolean ignoresExplosion(Entity entity, boolean isHarmful) {
        return isHarmful && wears(entity, Enchantments.BLAST_PROTECTION);
    }

    /** Depth Strider IV. Bubble columns aren't currents and still lift and pull. */
    public static boolean ignoresCurrent(Entity entity, Fluid fluid) {
        return fluid.defaultFluidState().typeHolder().is(FluidIds.WATER) && wears(entity, Enchantments.DEPTH_STRIDER);
    }
}
