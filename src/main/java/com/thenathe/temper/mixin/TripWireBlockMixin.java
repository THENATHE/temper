package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.durability.BrokenItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.TripWireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TripWireBlock.class)
public abstract class TripWireBlockMixin {
    @ModifyExpressionValue(method = "playerWillDestroy", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private boolean temper$dontDisarmWithBrokenShears(boolean isShears, @Local(argsOnly = true) Player player) {
        return isShears && !BrokenItems.isBroken(player.getMainHandItem());
    }
}
