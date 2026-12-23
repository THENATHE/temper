package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.thenathe.temper.pinnacle.behaviour.StandfastPinnacles;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;

/** The push of Punch. The one every arrow has is in {@link WornPinnaclesMixin}. */
@Mixin(AbstractArrow.class)
public abstract class ArrowPushMixin {
    @WrapMethod(method = "doKnockback")
    private void temper$dontPush(LivingEntity target, DamageSource source, Operation<Void> original) {
        if (!StandfastPinnacles.ignoresPushOf(target, source)) {
            original.call(target, source);
        }
    }
}
