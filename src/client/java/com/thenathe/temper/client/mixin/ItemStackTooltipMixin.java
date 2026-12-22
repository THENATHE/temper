package com.thenathe.temper.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.thenathe.temper.client.EnchantmentTooltips;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemStack.class)
public abstract class ItemStackTooltipMixin {
    @WrapMethod(method = "addDetailsToTooltip")
    private void temper$nameItem(Item.TooltipContext context, TooltipDisplay display, @Nullable Player player, TooltipFlag flag,
            Consumer<Component> lines, Operation<Void> original) {
        EnchantmentTooltips.describe((ItemStack) (Object) this, () -> original.call(context, display, player, flag, lines));
    }
}
