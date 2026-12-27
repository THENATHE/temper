package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.curse.Curses;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** As at a grindstone: two items don't become one if either refuses repairs. */
@Mixin(RepairItemRecipe.class)
public abstract class CursedRepairRecipeMixin {
    @ModifyReturnValue(method = "canCombine", at = @At("RETURN"))
    private static boolean temper$refuseRepair(boolean canCombine, ItemStack first, ItemStack second) {
        return canCombine && !Curses.refusesRepair(first) && !Curses.refusesRepair(second);
    }
}
