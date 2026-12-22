package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.WiderEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Mending and Infinity go together. */
@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {
    @ModifyReturnValue(method = "areCompatible", at = @At("RETURN"))
    private static boolean temper$allowMendingWithInfinity(boolean compatible, Holder<Enchantment> enchantment, Holder<Enchantment> other) {
        return compatible || WiderEnchantments.isMendingWithInfinity(enchantment, other);
    }
}
