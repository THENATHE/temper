package com.thenathe.temper.mixin;

import com.thenathe.temper.TemperComponents;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin {
    /** Curses are the only enchantments that survive a grindstone, and they are never at rest. */
    @Inject(method = "removeNonCursesFrom", at = @At("HEAD"))
    private void temper$removeResting(ItemStack item, CallbackInfoReturnable<ItemStack> callback) {
        item.remove(TemperComponents.RESTING_ENCHANTMENTS);
    }
}
