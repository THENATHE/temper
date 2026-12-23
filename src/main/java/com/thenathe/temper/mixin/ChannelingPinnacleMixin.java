package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.pinnacle.behaviour.ChannelingPinnacle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.SummonEntityEffect;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SummonEntityEffect.class)
public abstract class ChannelingPinnacleMixin {
    @ModifyExpressionValue(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;spawn("
            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntitySpawnReason;)"
            + "Lnet/minecraft/world/entity/Entity;"))
    private @Nullable Entity temper$tameLightning(@Nullable Entity summoned, @Local(argsOnly = true) EnchantedItemInUse item) {
        ChannelingPinnacle.onSummoned(summoned, item);
        return summoned;
    }
}
