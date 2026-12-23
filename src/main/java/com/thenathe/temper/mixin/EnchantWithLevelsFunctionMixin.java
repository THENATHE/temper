package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.curse.CursedLoot;
import com.thenathe.temper.loot.LootEnchantments;
import com.thenathe.temper.pinnacle.behaviour.FishingPinnacles;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantWithLevelsFunction.class)
public abstract class EnchantWithLevelsFunctionMixin {
    @Shadow
    @Final
    private Optional<HolderSet<Enchantment>> options;

    @ModifyExpressionValue(method = "run", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/level/storage/loot/functions/EnchantWithLevelsFunction;options:Ljava/util/Optional;"))
    private Optional<HolderSet<Enchantment>> temper$chooseFrom(Optional<HolderSet<Enchantment>> options,
            @Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) LootContext context) {
        Optional<HolderSet<Enchantment>> allowed = LootEnchantments.options(options, stack, context.getLevel().registryAccess());
        return FishingPinnacles.options(CursedLoot.withOneCurse(allowed, stack, context.getRandom()), stack, context);
    }

    @ModifyReturnValue(method = "run", at = @At("RETURN"))
    private ItemStack temper$addPastUse(ItemStack result, ItemStack stack, LootContext context) {
        CursedLoot.maybeCurse(result, options, context.getRandom(), context.getLevel().registryAccess());
        return LootEnchantments.withPastUse(result, context.getRandom());
    }
}
