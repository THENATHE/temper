package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.pinnacle.Pinnacle;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemCombinerMenu.class)
public abstract class ItemCombinerMenuMixin {
    @Shadow
    @Final
    protected ResultContainer resultSlots;

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void temper$requireLevels(Player player, boolean hasItem, CallbackInfoReturnable<Boolean> callback) {
        ItemStack result = resultSlots.getItem(0);
        if (Pinnacle.isPreview(result) && !Pinnacle.canAfford(player, result)) {
            callback.setReturnValue(false);
        }
    }

    /** A shift-click moves the item before it counts as taken, so the upgrade has to come first, once it is sure to fit. */
    @Inject(method = "quickMoveStack", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/inventory/ItemCombinerMenu;moveItemStackTo(Lnet/minecraft/world/item/ItemStack;IIZ)Z"))
    private void temper$completeUpgradeFirst(Player player, int slotIndex, CallbackInfoReturnable<ItemStack> callback,
            @Local(ordinal = 1) ItemStack stack) {
        if (!Pinnacle.isPreview(stack)) {
            return;
        }
        if (player.getInventory().getFreeSlot() < 0) {
            callback.setReturnValue(ItemStack.EMPTY);
        } else if (player instanceof ServerPlayer serverPlayer) {
            Pinnacle.complete(serverPlayer, stack);
        }
    }
}
