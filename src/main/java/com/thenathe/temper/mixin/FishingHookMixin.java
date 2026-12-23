package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.thenathe.temper.pinnacle.behaviour.FishingPinnacles;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
    @ModifyExpressionValue(method = "catchingFish", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;canSeeSky(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean temper$biteUnderRoof(boolean canSeeSky) {
        return canSeeSky || FishingPinnacles.ignoresRoof((FishingHook) (Object) this);
    }
}
