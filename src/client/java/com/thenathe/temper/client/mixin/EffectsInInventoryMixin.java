package com.thenathe.temper.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.thenathe.temper.pinnacle.behaviour.ClearSight;
import java.util.Collection;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Seeing under water with Respiration is no potion, so the inventory doesn't list it. */
@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getActiveEffects()Ljava/util/Collection;"))
    private Collection<MobEffectInstance> temper$leaveOutClearSight(Collection<MobEffectInstance> effects) {
        return effects.stream().anyMatch(ClearSight::isSentCopy)
                ? effects.stream().filter(effect -> !ClearSight.isSentCopy(effect)).toList()
                : effects;
    }
}
