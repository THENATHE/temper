package com.thenathe.temper.mixin;

import com.thenathe.temper.loot.GuaranteedDrops;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.SkeletonTrapGoal;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkeletonTrapGoal.class)
public abstract class SkeletonTrapGoalMixin {
    @Inject(method = "enchant", at = @At("TAIL"))
    private void temper$guaranteeBow(Skeleton skeleton, EquipmentSlot slot, DifficultyInstance difficulty, CallbackInfo callback) {
        if (slot == EquipmentSlot.MAINHAND) {
            GuaranteedDrops.mark(skeleton, slot);
        } else {
            GuaranteedDrops.markIfWorthwhile(skeleton, slot);
        }
    }
}
