package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.curse.Curses;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Experience goes past an item that refuses repairs, and on to the others or to the player. */
@Mixin(EnchantmentHelper.class)
public abstract class CursedMendingMixin {
    @ModifyExpressionValue(method = "getRandomItemWith", at = @At(value = "INVOKE", target = "Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"))
    private static boolean temper$refuseExperience(boolean wanted, DataComponentType<?> effect, @Local ItemStack item) {
        return wanted && (effect != EnchantmentEffectComponents.REPAIR_WITH_XP || !Curses.refusesRepair(item));
    }
}
