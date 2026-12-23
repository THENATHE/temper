package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.pinnacle.behaviour.StandfastPinnacles;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
    @ModifyExpressionValue(method = "hurtEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isPushedByExplosions()Z"))
    private boolean temper$standAgainstExplosion(boolean isPushed, @Local Entity entity, @Local(name = "shouldDamageEntity") boolean isHarmful) {
        return isPushed && !StandfastPinnacles.ignoresExplosion(entity, isHarmful);
    }
}
