package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.pinnacle.behaviour.BreachPinnacle;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class BreachPinnacleMixin {
    @ModifyReturnValue(method = "getSecondsToDisableBlocking", at = @At("RETURN"))
    private float temper$disableShield(float seconds) {
        return BreachPinnacle.secondsWithoutShield(((LivingEntity) (Object) this).getWeaponItem(), seconds);
    }
}
