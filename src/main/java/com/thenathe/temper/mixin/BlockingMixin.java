package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.enchantment.ShieldEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** What shield enchantments do on a block, and how long Cleaving disables a shield. */
@Mixin(LivingEntity.class)
public abstract class BlockingMixin {
    @Shadow
    public abstract ItemStack getWeaponItem();

    @WrapOperation(method = "applyItemBlocking", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/BlocksAttacks;"
            + "hurtBlockingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;"
            + "Lnet/minecraft/world/InteractionHand;F)V"))
    private void temper$onBlocked(BlocksAttacks blocksAttacks, Level level, ItemStack shield, LivingEntity defender, InteractionHand hand, float blocked,
            Operation<Void> original, @Local(argsOnly = true) DamageSource source) {
        original.call(blocksAttacks, level, shield, defender, hand, blocked);
        if (blocked > 0 && level instanceof ServerLevel serverLevel) {
            ShieldEnchantments.onBlocked(serverLevel, defender, shield, source);
        }
    }

    @ModifyReturnValue(method = "getSecondsToDisableBlocking", at = @At("RETURN"))
    private float temper$cleave(float seconds) {
        return ShieldEnchantments.disablesFor(seconds, getWeaponItem());
    }
}
