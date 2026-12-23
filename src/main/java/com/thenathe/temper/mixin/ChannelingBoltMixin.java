package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.pinnacle.behaviour.ChannelingPinnacle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightningBolt.class)
public abstract class ChannelingBoltMixin implements ChannelingPinnacle.Bolt {
    @Unique
    private boolean temper$isTame;

    @Unique
    private @Nullable Entity temper$thrower;

    @Override
    public void temper$spare(@Nullable Entity thrower) {
        temper$isTame = true;
        temper$thrower = thrower;
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;thunderHit(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LightningBolt;)V"))
    private void temper$spareThrowerAndDrops(Entity struck, ServerLevel level, LightningBolt bolt, Operation<Void> original) {
        if (!temper$isTame || !ChannelingPinnacle.isSpared(struck, temper$thrower)) {
            original.call(struck, level, bolt);
        }
    }

    /** Fire on the ground would burn the drops, and the thrower, a moment later. */
    @Inject(method = "spawnFire", at = @At("HEAD"), cancellable = true)
    private void temper$startNoFire(int additionalSources, CallbackInfo callback) {
        if (temper$isTame) {
            callback.cancel();
        }
    }
}
