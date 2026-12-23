package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.deeds.MiningDeeds;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.silktouch.PickedUpBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    /** What a block drops is worked out as if a broken tool weren't there. */
    @ModifyExpressionValue(method = "destroyBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;copy()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack temper$destroyByHand(ItemStack tool) {
        return BrokenItems.isBroken(tool) ? ItemStack.EMPTY : tool;
    }

    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;playerDestroy(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void temper$pickUpWhole(Block block, ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state,
            @Nullable BlockEntity blockEntity, ItemStack tool, Operation<Void> original) {
        if (!PickedUpBlocks.pickUp(level, player, pos, state, blockEntity, tool)) {
            MiningDeeds.whileDropping(player, player.getMainHandItem(), () -> original.call(block, level, player, pos, state, blockEntity, tool));
        }
    }
}
