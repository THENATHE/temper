package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.curse.CursedWearer;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What curses do to whoever wears or holds the item. */
@Mixin(LivingEntity.class)
public abstract class CursedWearerMixin {
    /** Players are looked at every tick, so that a changed setting reaches them at once; creatures only when their gear changes. */
    @Inject(method = "detectEquipmentUpdates", at = @At("TAIL"))
    private void temper$updateCurses(CallbackInfo callback, @Local @Nullable Map<EquipmentSlot, ItemStack> changedItems) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (changedItems != null || self instanceof Player) {
            CursedWearer.updateAttributes(self);
        }
    }

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float temper$hitRecklessly(float damage, ServerLevel level, DamageSource source) {
        return CursedWearer.damage((LivingEntity) (Object) this, source, damage);
    }

    @WrapOperation(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void temper$feedAttacker(LivingEntity victim, ServerLevel level, DamageSource source, float damage, Operation<Void> original) {
        float before = CursedWearer.vitality(victim);
        original.call(victim, level, source, damage);
        CursedWearer.feed(source, before - CursedWearer.vitality(victim));
    }
}
