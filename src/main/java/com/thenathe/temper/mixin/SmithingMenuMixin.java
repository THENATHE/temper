package com.thenathe.temper.mixin;

import com.thenathe.temper.pinnacle.Pinnacle;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin {
    /** Picking the item up, swapping it into a slot and throwing it all end here, with the item itself. */
    @Inject(method = "onTake", at = @At("HEAD"))
    private void temper$completeUpgrade(Player player, ItemStack carried, CallbackInfo callback) {
        if (player instanceof ServerPlayer serverPlayer) {
            Pinnacle.complete(serverPlayer, carried);
        }
    }
}
