package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.thenathe.temper.pinnacle.behaviour.ClearSight;
import com.thenathe.temper.pinnacle.behaviour.FeatherFallingPinnacle;
import com.thenathe.temper.pinnacle.behaviour.FireProtectionPinnacle;
import com.thenathe.temper.pinnacle.behaviour.FrostWalkerPinnacle;
import com.thenathe.temper.pinnacle.behaviour.StandfastPinnacles;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What upgraded armour does for whoever wears it. */
@Mixin(LivingEntity.class)
public abstract class WornPinnaclesMixin {
    @ModifyReturnValue(method = "isInvulnerableTo", at = @At("RETURN"))
    private boolean temper$protectWearer(boolean invulnerable, ServerLevel level, DamageSource source) {
        LivingEntity wearer = (LivingEntity) (Object) this;
        return invulnerable || FeatherFallingPinnacle.isImmune(wearer, source) || FireProtectionPinnacle.isImmune(wearer, source);
    }

    @WrapWithCondition(method = "dealDefaultKnockback", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDDLnet/minecraft/world/damagesource/DamageSource;F)V"))
    private boolean temper$standAgainstArrows(LivingEntity wearer, double power, double x, double z, DamageSource source, float damage) {
        return !StandfastPinnacles.ignoresPushOf(wearer, source);
    }

    @Inject(method = "onChangedBlock", at = @At("TAIL"))
    private void temper$walkOnLava(ServerLevel level, BlockPos pos, CallbackInfo callback) {
        FrostWalkerPinnacle.onStep(level, (LivingEntity) (Object) this);
    }

    /** Merging the two would leave the potion with this one's length, or end it with this one. */
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"))
    private void temper$makeWayForNightVision(MobEffectInstance effect, @Nullable Entity source, CallbackInfoReturnable<Boolean> callback) {
        LivingEntity wearer = (LivingEntity) (Object) this;
        if (ClearSight.givesWayTo(effect) && ClearSight.isOn(wearer)) {
            wearer.removeEffectNoUpdate(MobEffects.NIGHT_VISION);
        }
    }

    @ModifyExpressionValue(method = "addAdditionalSaveData", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<MobEffectInstance> temper$dontSaveClearSight(Collection<MobEffectInstance> effects) {
        return ClearSight.without(effects);
    }
}
