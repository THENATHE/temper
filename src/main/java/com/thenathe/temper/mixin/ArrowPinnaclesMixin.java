package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.pinnacle.behaviour.FlamePinnacle;
import com.thenathe.temper.pinnacle.behaviour.PiercingPinnacle;
import com.thenathe.temper.pinnacle.behaviour.PunchPinnacle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What arrows shot from a bow or crossbow with a pinnacle do differently: Flame, Piercing and Punch. */
@Mixin(AbstractArrow.class)
public abstract class ArrowPinnaclesMixin implements PunchPinnacle.Arrow {
    @Unique
    private boolean temper$pulls;

    @Shadow
    protected abstract ItemStack getPickupItem();

    @Override
    public void temper$pull() {
        temper$pulls = true;
    }

    @ModifyArg(method = "onHitEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;igniteForSeconds(F)V"))
    private float temper$burnLonger(float seconds) {
        return FlamePinnacle.burnTime((AbstractArrow) (Object) this, seconds);
    }

    @Inject(method = "onHitBlock", at = @At("TAIL"))
    private void temper$lightBlocks(BlockHitResult hit, CallbackInfo callback) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        if (arrow.level() instanceof ServerLevel level) {
            FlamePinnacle.light(arrow, level, hit.getBlockPos());
        }
    }

    /** The first two times: at the end of its piercing, and after a hit once it no longer pierces. The third drops it already. */
    @WrapOperation(method = "onHitEntity", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;discard()V", ordinal = 0),
            @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;discard()V", ordinal = 1)})
    private void temper$dropBolt(AbstractArrow arrow, Operation<Void> original) {
        if (PiercingPinnacle.leavesItem(arrow)) {
            arrow.spawnAtLocation((ServerLevel) arrow.level(), getPickupItem(), 0.1F);
        }
        original.call(arrow);
    }

    @WrapOperation(method = "doKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;push(DDD)V"))
    private void temper$pullTarget(LivingEntity target, double x, double y, double z, Operation<Void> original) {
        if (temper$pulls) {
            original.call(target, -x, y, -z);
        } else {
            original.call(target, x, y, z);
        }
    }
}
