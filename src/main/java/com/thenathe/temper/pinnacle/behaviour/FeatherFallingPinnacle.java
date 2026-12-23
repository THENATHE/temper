package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantments;

/** Feather Falling V: arriving by ender pearl doesn't hurt. */
public final class FeatherFallingPinnacle {
    private FeatherFallingPinnacle() {
    }

    public static boolean isImmune(LivingEntity entity, DamageSource source) {
        return source.is(DamageTypes.ENDER_PEARL) && !BehaviourPinnacles.equipped(entity, Enchantments.FEATHER_FALLING).isEmpty();
    }
}
