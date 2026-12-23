package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.pinnacle.behaviour.StandfastPinnacles;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityFluidInteraction.class)
public abstract class EntityFluidInteractionMixin {
    @WrapOperation(method = "applyCurrentsTo", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/Fluid;getFlowScale(Lnet/minecraft/world/level/Level;)D"))
    private double temper$standAgainstCurrent(Fluid fluid, Level level, Operation<Double> original, @Local(argsOnly = true) Entity entity) {
        return StandfastPinnacles.ignoresCurrent(entity, fluid) ? 0 : original.call(fluid, level);
    }
}
