package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.deeds.Deed;
import com.thenathe.temper.deeds.Deeds;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PiercingWeapon.class)
public abstract class DeedPiercingWeaponMixin {
    /** Lunge has conditions of its own, so what counts is whether the stab really carried the attacker forward. */
    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;postPiercingAttack()V"))
    private void temper$reportLunge(LivingEntity attacker, Operation<Void> original, @Local(argsOnly = true) EquipmentSlot hand) {
        Vec3 before = attacker.getDeltaMovement();
        original.call(attacker);
        if (!attacker.level().isClientSide() && !attacker.getDeltaMovement().equals(before)) {
            Deeds.report(Deed.LUNGE, attacker.getItemBySlot(hand), 1, attacker);
        }
    }
}
