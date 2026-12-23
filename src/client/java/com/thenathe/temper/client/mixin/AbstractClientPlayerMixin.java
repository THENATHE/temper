package com.thenathe.temper.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.thenathe.temper.ranged.BowDraw;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The view closes in as a bow is drawn, faster with Quick Charge. */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @ModifyExpressionValue(method = "getFieldOfViewModifier", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;getTicksUsingItem()I"))
    private int temper$drawFaster(int ticks) {
        AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        return BowDraw.equivalentTicks(player.getUseItem(), player, ticks);
    }
}
