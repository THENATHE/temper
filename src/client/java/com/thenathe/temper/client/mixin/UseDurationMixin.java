package com.thenathe.temper.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.ranged.BowDraw;
import net.minecraft.client.renderer.item.properties.numeric.UseDuration;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Item models pick the picture of a drawn bow by this. */
@Mixin(UseDuration.class)
public abstract class UseDurationMixin {
    @WrapOperation(method = "get", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/properties/numeric/UseDuration;useDuration(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int temper$drawFaster(ItemStack stack, LivingEntity user, Operation<Integer> original) {
        return BowDraw.equivalentTicks(stack, user, original.call(stack, user));
    }
}
