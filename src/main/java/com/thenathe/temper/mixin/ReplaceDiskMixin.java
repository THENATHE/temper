package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.thenathe.temper.leveling.AnimalArmorProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.ReplaceDisk;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Frost Walker on an animal's armour learns from the ice it makes. */
@Mixin(ReplaceDisk.class)
public abstract class ReplaceDiskMixin {
    @ModifyExpressionValue(method = "apply", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean temper$noticeIce(boolean placed, @Share("placedAny") LocalBooleanRef placedAny) {
        placedAny.set(placedAny.get() || placed);
        return placed;
    }

    @Inject(method = "apply", at = @At("TAIL"))
    private void temper$teachAnimalArmor(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position,
            CallbackInfo callback, @Share("placedAny") LocalBooleanRef placedAny) {
        if (placedAny.get()) {
            AnimalArmorProgress.onWork(item, 1);
        }
    }
}
