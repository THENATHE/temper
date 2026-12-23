package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.pinnacle.behaviour.SwiftSneakPinnacle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.SculkSensorBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A step on the sensor itself is a vibration of its own, which even sneaking doesn't avoid. */
@Mixin(SculkSensorBlock.class)
public abstract class SculkSensorBlockMixin {
    @ModifyExpressionValue(method = "stepOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/SculkSensorBlock;canActivate(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean temper$dontFeelSilentStep(boolean canActivate, @Local(argsOnly = true) Entity entity) {
        return canActivate && !SwiftSneakPinnacle.stepsSilently(entity);
    }
}
