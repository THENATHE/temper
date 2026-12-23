package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.trident.WetImpaling;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantedDamageMixin {
    @ModifyReturnValue(method = "modifyDamage", at = @At("RETURN"))
    private static float temper$impaleWetTargets(float damage, ServerLevel level, ItemStack weapon, Entity victim, DamageSource source) {
        return WetImpaling.addTo(damage, level, weapon, victim, source);
    }
}
