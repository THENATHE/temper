package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.thenathe.temper.curse.CurseBargain;
import com.thenathe.temper.curse.Curses;
import com.thenathe.temper.history.HistoryKeeper;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** A grindstone doesn't make one item of two if either refuses repairs. */
@Mixin(GrindstoneMenu.class)
public abstract class CursedGrindstoneMixin {
    @WrapMethod(method = "mergeItems")
    private ItemStack temper$mergeCursed(ItemStack input, ItemStack additional, Operation<ItemStack> original) {
        if (Curses.refusesRepair(input) || Curses.refusesRepair(additional)) {
            return ItemStack.EMPTY;
        }
        ItemStack result = original.call(input, additional);
        CurseBargain.passOn(input, additional, result);
        if (result.getDamageValue() < input.getDamageValue()) {
            HistoryKeeper.noteRepair(result);
        }
        return result;
    }
}
