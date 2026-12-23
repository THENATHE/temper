package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.pinnacle.behaviour.LoyaltyPinnacle;
import com.thenathe.temper.pinnacle.behaviour.SharpnessPinnacles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What the weapon has to do with what a creature drops. Players' own drops don't come through here. */
@Mixin(LivingEntity.class)
public abstract class KillDropsMixin {
    @WrapOperation(method = "die", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void temper$bringDropsBack(LivingEntity slain, ServerLevel level, DamageSource source, Operation<Void> original) {
        LoyaltyPinnacle.drop(source, () -> original.call(slain, level, source));
    }

    @WrapOperation(method = "dropAllDeathLoot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V"))
    private void temper$dropMore(LivingEntity slain, ServerLevel level, DamageSource source, boolean playerKilled, Operation<Void> original) {
        SharpnessPinnacles.drop(slain, level, source, () -> original.call(slain, level, source, playerKilled));
    }
}
