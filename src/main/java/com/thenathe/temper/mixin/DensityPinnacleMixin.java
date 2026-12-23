package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.pinnacle.behaviour.DensityPinnacle;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.MaceItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MaceItem.class)
public abstract class DensityPinnacleMixin {
    @ModifyExpressionValue(method = "getAttackDamageBonus", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;fallDistance:D"))
    private double temper$fallFurther(double fallen, @Local(argsOnly = true) DamageSource source) {
        return DensityPinnacle.fallDistance(source.getWeaponItem(), fallen);
    }
}
