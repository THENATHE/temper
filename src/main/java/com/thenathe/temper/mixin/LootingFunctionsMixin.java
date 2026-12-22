package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.durability.MendingPerks;
import com.thenathe.temper.loot.PerkRoll;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The two places where loot looks at the killer's Looting. */
@Mixin({EnchantedCountIncreaseFunction.class, LootItemRandomChanceWithEnchantedBonusCondition.class})
public abstract class LootingFunctionsMixin {
    @WrapOperation(method = {"run", "test"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int temper$raiseLooting(Holder<Enchantment> enchantment, LivingEntity killer, Operation<Integer> original,
            @Local(argsOnly = true) LootContext context) {
        return MendingPerks.lootingLevel(enchantment, original.call(enchantment, killer), killer, ((PerkRoll) context).temper$perkRoll());
    }
}
