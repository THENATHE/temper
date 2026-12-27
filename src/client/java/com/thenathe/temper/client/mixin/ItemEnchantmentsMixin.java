package com.thenathe.temper.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.client.EnchantmentTooltips;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEnchantments.class)
public abstract class ItemEnchantmentsMixin {
    @WrapOperation(method = "addToTooltip", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getFullname(Lnet/minecraft/core/Holder;I)Lnet/minecraft/network/chat/Component;"))
    private Component temper$nameEnchantment(Holder<Enchantment> enchantment, int level, Operation<Component> original) {
        return EnchantmentTooltips.name(original.call(enchantment, level), enchantment, level);
    }

    @WrapOperation(method = "addToTooltip", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void temper$addProgress(Consumer<Component> lines, Object name, Operation<Void> original, @Local Holder<Enchantment> enchantment) {
        original.call(lines, name);
        EnchantmentTooltips.addBelow(enchantment, ((ItemEnchantments) (Object) this).getLevel(enchantment), lines);
    }

    @Inject(method = "addToTooltip", at = @At("TAIL"))
    private void temper$addAfterwards(Item.TooltipContext context, Consumer<Component> lines, TooltipFlag flag, DataComponentGetter components,
            CallbackInfo callback) {
        EnchantmentTooltips.addResting(context.registries(), lines);
        EnchantmentTooltips.addHint(context.registries(), lines);
    }
}
