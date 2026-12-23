package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.pinnacle.behaviour.KnockbackPinnacle;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Players knock back in a method of their own. */
@Mixin({LivingEntity.class, Player.class})
public abstract class KnockbackPinnacleMixin {
    @WrapOperation(method = "causeExtraKnockback", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V"))
    private void temper$throwUp(LivingEntity target, double power, double x, double z, DamageSource source, float damage, boolean comesFromEffect,
            Operation<Void> original) {
        Runnable knockback = () -> original.call(target, power, x, z, source, damage, comesFromEffect);
        if (comesFromEffect) {
            KnockbackPinnacle.knockBack(((LivingEntity) (Object) this).getWeaponItem(), target, knockback);
        } else {
            knockback.run();
        }
    }
}
