package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.enchantment.ElytraEnchantments;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LivingEntity.class)
public abstract class GlidingMixin {
    @ModifyReturnValue(method = "updateFallFlyingMovement", at = @At("RETURN"))
    private Vec3 temper$easeDrag(Vec3 movement) {
        return ElytraEnchantments.easeDrag(movement, (LivingEntity) (Object) this);
    }

    @ModifyArg(method = "handleFallFlyingCollisions", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private float temper$cushion(float damage) {
        return ElytraEnchantments.cushion((LivingEntity) (Object) this, damage);
    }
}
