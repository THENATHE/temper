package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.pinnacle.behaviour.MultishotPinnacle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentHelper.class)
public abstract class MultishotPinnacleMixin {
    @ModifyReturnValue(method = "processProjectileCount", at = @At("RETURN"))
    private static int temper$moreBolts(int bolts, ServerLevel level, ItemStack weapon, Entity shooter, int count) {
        return MultishotPinnacle.bolts(weapon, bolts);
    }

    @ModifyReturnValue(method = "processProjectileSpread", at = @At("RETURN"))
    private static float temper$widerSpread(float spread, ServerLevel level, ItemStack weapon, Entity shooter, float angle) {
        return MultishotPinnacle.spread(weapon, spread);
    }
}
