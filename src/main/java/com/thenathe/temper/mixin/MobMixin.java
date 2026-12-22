package com.thenathe.temper.mixin;

import com.thenathe.temper.loot.GuaranteedDrops;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobMixin {
    @Inject(method = "enchantSpawnedEquipment", at = @At("TAIL"))
    private void temper$guaranteeDrop(ServerLevelAccessor level, EquipmentSlot slot, RandomSource random, float chance,
            DifficultyInstance difficulty, CallbackInfo callback) {
        GuaranteedDrops.markIfWorthwhile((Mob) (Object) this, slot);
    }
}
