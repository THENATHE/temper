package com.thenathe.temper.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.ranged.BowDraw;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The hand pulls back and trembles by the time that is left, which has to agree with how far the bow is drawn. */
@Mixin(FirstPersonHandsAndItems.class)
public abstract class FirstPersonHandsAndItemsMixin {
    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getUseItemRemainingTicks()I"))
    private int temper$drawFaster(int remaining, @Local(argsOnly = true) LocalPlayer player) {
        ItemStack used = player.getUseItem();
        int held = used.getUseDuration(player) - remaining;
        return remaining + held - BowDraw.equivalentTicks(used, player, held);
    }
}
