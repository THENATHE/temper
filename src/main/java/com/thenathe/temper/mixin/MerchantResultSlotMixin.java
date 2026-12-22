package com.thenathe.temper.mixin;

import com.thenathe.temper.trading.UnidentifiedBooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MerchantResultSlot.class)
public abstract class MerchantResultSlotMixin {
    @Inject(method = "onTake", at = @At("HEAD"))
    private void temper$identifyBook(Player player, ItemStack carried, CallbackInfo callback) {
        if (player instanceof ServerPlayer serverPlayer) {
            UnidentifiedBooks.identify(serverPlayer, carried);
        }
    }
}
