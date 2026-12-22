package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.silktouch.PickedUpBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    /** A spawner that was picked up gets its creature back whoever places it. */
    @ModifyExpressionValue(method = "updateCustomBlockEntityTag", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntityType;onlyOpCanSetNbt()Z"))
    private static boolean temper$trustPickedUpData(boolean onlyOperators, @Local(argsOnly = true) Level level, @Local(argsOnly = true) ItemStack stack) {
        return onlyOperators && !(level instanceof ServerLevel serverLevel && PickedUpBlocks.hasGenuineData(serverLevel, stack));
    }
}
