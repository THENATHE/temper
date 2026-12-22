package com.thenathe.temper.mixin;

import com.thenathe.temper.durability.BrokenItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.PiercingWeapon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Spears attack by themselves rather than through the player's normal attack. */
@Mixin(PiercingWeapon.class)
public abstract class PiercingWeaponMixin {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void temper$refuseWhenBroken(LivingEntity attacker, EquipmentSlot hand, CallbackInfo callback) {
        if (BrokenItems.isBroken(attacker.getItemBySlot(hand))) {
            callback.cancel();
        }
    }
}
