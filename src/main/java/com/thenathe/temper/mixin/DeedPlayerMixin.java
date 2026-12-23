package com.thenathe.temper.mixin;

import com.thenathe.temper.deeds.Deed;
import com.thenathe.temper.deeds.Deeds;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class DeedPlayerMixin {
    /** The game only pushes away what the sweep has hurt. */
    @Inject(method = "doSweepAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDDLnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void temper$reportSweep(Entity target, float damage, DamageSource source, float strength, CallbackInfo callback) {
        Player player = (Player) (Object) this;
        Deeds.report(Deed.SWEEP, player.getMainHandItem(), 1, player);
    }

    @Inject(method = "startAutoSpinAttack", at = @At("TAIL"))
    private void temper$reportRiptide(int ticks, float damage, ItemStack trident, CallbackInfo callback) {
        Player player = (Player) (Object) this;
        if (!player.level().isClientSide()) {
            Deeds.report(Deed.RIPTIDE, trident, 1, player);
        }
    }
}
