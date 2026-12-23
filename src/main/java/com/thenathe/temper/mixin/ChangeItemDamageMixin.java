package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.thenathe.temper.pinnacle.behaviour.WearlessPinnacles;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.effects.ChangeItemDamage;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChangeItemDamage.class)
public abstract class ChangeItemDamageMixin {
    @WrapWithCondition(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V"))
    private boolean temper$spareItem(ItemStack stack, int wear, ServerLevel level, @Nullable ServerPlayer player, Consumer<ItemStack> onBreak) {
        return !WearlessPinnacles.spares(stack, wear, player);
    }
}
