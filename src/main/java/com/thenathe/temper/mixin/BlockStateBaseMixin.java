package com.thenathe.temper.mixin;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.durability.BrokenItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
    /** Some blocks act on the tool themselves, such as TNT on flint and steel; they see an empty hand instead. */
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void temper$hideBrokenTool(ItemStack stack, Level level, Player player, InteractionHand hand, BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> callback) {
        if (BrokenItems.isBroken(stack) && ((BlockState) (Object) this).is(TemperTags.WORKED_BY_TOOLS)) {
            callback.setReturnValue(InteractionResult.TRY_WITH_EMPTY_HAND);
        }
    }
}
