package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.trading.UnidentifiedBooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MerchantMenu.class)
public abstract class MerchantMenuMixin {
    /** A shift-click moves the book before it counts as taken, so it is identified first, once it is sure to fit. */
    @Inject(method = "quickMoveStack", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/inventory/MerchantMenu;moveItemStackTo(Lnet/minecraft/world/item/ItemStack;IIZ)Z"))
    private void temper$identifyBookFirst(Player player, int slotIndex, CallbackInfoReturnable<ItemStack> callback,
            @Local(ordinal = 1) ItemStack stack) {
        if (!UnidentifiedBooks.isUnidentified(stack)) {
            return;
        }
        if (player.getInventory().getFreeSlot() < 0) {
            callback.setReturnValue(ItemStack.EMPTY);
        } else if (player instanceof ServerPlayer serverPlayer) {
            UnidentifiedBooks.identify(serverPlayer, stack);
        }
    }
}
