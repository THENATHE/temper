package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.deeds.MiningDeeds;
import com.thenathe.temper.durability.MendingPerks;
import com.thenathe.temper.loot.PerkRoll;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The two places where loot looks at the tool's Fortune. */
@Mixin({ApplyBonusCount.class, BonusLevelTableCondition.class})
public abstract class FortuneFunctionsMixin {
    @WrapOperation(method = {"run", "test"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getItemEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ItemInstance;)I"))
    private int temper$raiseFortune(Holder<Enchantment> enchantment, ItemInstance tool, Operation<Integer> original,
            @Local(argsOnly = true) LootContext context) {
        int level = original.call(enchantment, tool);
        MiningDeeds.noteFortune(enchantment, level);
        return MendingPerks.fortuneLevel(enchantment, level, tool, ((PerkRoll) context).temper$perkRoll());
    }
}
