package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.thenathe.temper.durability.PvpArmorWear;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LivingEntity.class)
public abstract class DurabilityLivingEntityMixin {
    @WrapMethod(method = "doHurtEquipment")
    private void temper$noteAttacker(DamageSource source, float damage, EquipmentSlot[] slots, Operation<Void> original) {
        PvpArmorWear.whileHit((LivingEntity) (Object) this, source, () -> original.call(source, damage, slots));
    }
}
