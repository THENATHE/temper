package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.pinnacle.behaviour.InfinityPinnacle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentHelper.class)
public abstract class InfinityPinnacleMixin {
    @ModifyReturnValue(method = "processAmmoUse", at = @At("RETURN"))
    private static int temper$keepArrow(int used, ServerLevel level, ItemStack weapon, ItemStack ammo, int amount) {
        return InfinityPinnacle.ammoUsed(weapon, ammo, used);
    }
}
