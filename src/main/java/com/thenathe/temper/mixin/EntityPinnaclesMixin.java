package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.thenathe.temper.pinnacle.behaviour.FireProtectionPinnacle;
import com.thenathe.temper.pinnacle.behaviour.SwiftSneakPinnacle;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityPinnaclesMixin {
    /** Lava sets fire to whoever touches it, and then hurts them. */
    @Inject(method = {"lavaIgnite", "lavaHurt"}, at = @At("HEAD"), cancellable = true)
    private void temper$shelterFromLava(CallbackInfo callback) {
        if ((Object) this instanceof LivingEntity wearer && FireProtectionPinnacle.sheltersFromLava(wearer)) {
            callback.cancel();
        }
    }

    @WrapWithCondition(method = "vibrationAndSoundEffectsFromBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V"))
    private boolean temper$stepSilently(Level level, Holder<GameEvent> event, Vec3 position, GameEvent.Context context) {
        return !SwiftSneakPinnacle.stepsSilently((Entity) (Object) this);
    }
}
