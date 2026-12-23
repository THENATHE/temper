package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.thenathe.temper.pinnacle.behaviour.MiningPinnacles;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class MiningPinnaclesMixin {
    @ModifyExpressionValue(method = "getDestroySpeed", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;onGround()Z"))
    private boolean temper$mineSteadily(boolean onGround) {
        return onGround || MiningPinnacles.isSteadyOffTheGround((Player) (Object) this);
    }

    @ModifyExpressionValue(method = "getDestroySpeed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D"))
    private double temper$mineUnderWater(double speed) {
        return MiningPinnacles.underWater((Player) (Object) this, speed);
    }
}
