package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.thenathe.temper.pinnacle.behaviour.ClearSight;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Someone back from the End gets copies of their effects, and a copy of this one would look like a potion's. */
@Mixin(ServerPlayer.class)
public abstract class ClearSightMixin {
    @ModifyExpressionValue(method = "restoreFrom", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;getActiveEffects()Ljava/util/Collection;"))
    private Collection<MobEffectInstance> temper$dontCopyClearSight(Collection<MobEffectInstance> effects) {
        return ClearSight.without(effects);
    }
}
