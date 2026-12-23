package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.pinnacle.behaviour.SweepingEdgePinnacle;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs on both sides, which come to the same result from the same rules, so the indicator matches what the server does. */
@Mixin(Player.class)
public abstract class SweepingEdgePinnacleMixin {
    @Unique
    private boolean temper$hasSwept;

    @Unique
    private int temper$sweptAt;

    @ModifyReturnValue(method = "isSweepAttack", at = @At("RETURN"))
    private boolean temper$rememberSweep(boolean sweeps) {
        temper$hasSwept = sweeps;
        temper$sweptAt = ((Player) (Object) this).tickCount;
        return sweeps;
    }

    /** Swinging at nothing and changing items start an ordinary wait. */
    @Inject(method = "resetAttackStrengthTicker", at = @At("HEAD"))
    private void temper$forgetSweep(CallbackInfo callback) {
        if (!SweepingEdgePinnacle.isSameAttack(temper$sweptAt, ((Player) (Object) this).tickCount)) {
            temper$hasSwept = false;
        }
    }

    @ModifyReturnValue(method = "getCurrentItemAttackStrengthDelay", at = @At("RETURN"))
    private float temper$recoverSooner(float delay) {
        return SweepingEdgePinnacle.attackDelay(((Player) (Object) this).getMainHandItem(), temper$hasSwept, delay);
    }
}
