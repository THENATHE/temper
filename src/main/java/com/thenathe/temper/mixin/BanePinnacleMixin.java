package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.pinnacle.behaviour.BanePinnacle;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnchantmentHelper.class)
public abstract class BanePinnacleMixin {
    @ModifyReturnValue(method = "modifyDamage", at = @At("RETURN"))
    private static float temper$hurtMoreCreatures(float result, ServerLevel level, ItemStack weapon, Entity victim, DamageSource source, float damage) {
        return BanePinnacle.damage(weapon, victim, result);
    }

    @Inject(method = "doPostAttackEffectsWithItemSourceOnBreak", at = @At("TAIL"))
    private static void temper$slowMoreCreatures(ServerLevel level, Entity victim, DamageSource source, @Nullable ItemStack weapon,
            @Nullable Consumer<ItemStack> onBreak, CallbackInfo callback) {
        BanePinnacle.afterHit(level, weapon, victim, source);
    }
}
