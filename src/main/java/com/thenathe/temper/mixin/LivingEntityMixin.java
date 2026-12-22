package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.durability.BrokenItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A broken weapon hits like a fist, and a broken shield stops nothing. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @ModifyReturnValue(method = "getWeaponItem", at = @At("RETURN"))
    private ItemStack temper$fightByHand(ItemStack weapon) {
        return BrokenItems.isBroken(weapon) ? ItemStack.EMPTY : weapon;
    }

    @ModifyReturnValue(method = "getItemBlockingWith", at = @At("RETURN"))
    private @Nullable ItemStack temper$dontBlock(@Nullable ItemStack shield) {
        return shield != null && BrokenItems.isBroken(shield) ? null : shield;
    }
}
