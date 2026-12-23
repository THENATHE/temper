package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.enchantment.ElytraEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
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

    @WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
    private void temper$learnFromFlight(ItemStack wings, int wear, LivingEntity glider, EquipmentSlot slot, Operation<Void> original) {
        ElytraEnchantments.onSecondOfFlight(glider, wings);
        original.call(wings, wear, glider, slot);
    }
}
