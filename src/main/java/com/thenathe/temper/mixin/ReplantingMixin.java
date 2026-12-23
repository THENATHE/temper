package com.thenathe.temper.mixin;

import com.thenathe.temper.enchantment.Replanting;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ReplantingMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void temper$harvest(UseOnContext context, CallbackInfoReturnable<InteractionResult> callback) {
        if (Replanting.use(context)) {
            callback.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
