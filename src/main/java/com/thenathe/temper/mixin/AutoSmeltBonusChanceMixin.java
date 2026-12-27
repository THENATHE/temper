package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.pinnacle.behaviour.AutoSmeltPinnacle;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Auto-Smelt II: Fortune's share where it makes a drop likelier, such as flint and saplings. */
@Mixin(BonusLevelTableCondition.class)
public abstract class AutoSmeltBonusChanceMixin {
    @Shadow
    @Final
    private Holder<Enchantment> enchantment;

    @ModifyExpressionValue(method = "test", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getItemEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ItemInstance;)I"))
    private int temper$addShare(int level, @Local(argsOnly = true) LootContext context) {
        int fortune = AutoSmeltPinnacle.fortuneLevel(enchantment, level, context.getOptional(LootContextParams.TOOL));
        return fortune > 0 && AutoSmeltPinnacle.getsChance(context.getRandom().nextFloat()) ? fortune : level;
    }
}
