package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.pinnacle.behaviour.FireAspectPinnacle;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
public abstract class FireAspectPinnacleMixin {
    @ModifyReturnValue(method = "useOn", at = @At("RETURN"))
    private InteractionResult temper$lightFire(InteractionResult result, UseOnContext context) {
        return FireAspectPinnacle.use((ItemStack) (Object) this, context, result);
    }
}
