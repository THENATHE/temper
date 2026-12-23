package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.thenathe.temper.curse.CursedWear;
import com.thenathe.temper.curse.Curses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What curses change about wear and about repairs by the game's own rules. */
@Mixin(ItemStack.class)
public abstract class CursedItemMixin {
    @WrapMethod(method = "processDurabilityChange")
    private int temper$wearCursed(int amount, ServerLevel level, @Nullable ServerPlayer player, Operation<Integer> original) {
        int left = original.call(amount, level, player);
        return CursedWear.onUse((ItemStack) (Object) this, amount, left, level.getRandom(), player);
    }

    @ModifyReturnValue(method = "isValidRepairItem", at = @At("RETURN"))
    private boolean temper$refuseMaterial(boolean isValid) {
        return isValid && !Curses.refusesRepair((ItemStack) (Object) this);
    }
}
