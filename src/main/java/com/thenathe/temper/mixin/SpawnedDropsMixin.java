package com.thenathe.temper.mixin;

import com.thenathe.temper.pinnacle.behaviour.KillDrops;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class SpawnedDropsMixin {
    @Inject(method = "addFreshEntity", at = @At("HEAD"))
    private void temper$watchDrops(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        KillDrops.onAdded(entity);
    }
}
