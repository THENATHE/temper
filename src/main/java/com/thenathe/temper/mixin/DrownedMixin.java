package com.thenathe.temper.mixin;

import com.thenathe.temper.loot.GuaranteedDrops;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.monster.zombie.Drowned;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Drowned.class)
public abstract class DrownedMixin {
    @Inject(method = "populateDefaultEquipmentSlots", at = @At("TAIL"))
    private void temper$guaranteeTrident(RandomSource random, DifficultyInstance difficulty, CallbackInfo callback) {
        GuaranteedDrops.markTrident((Drowned) (Object) this);
    }
}
