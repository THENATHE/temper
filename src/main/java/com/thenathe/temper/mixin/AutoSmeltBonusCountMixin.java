package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.pinnacle.behaviour.AutoSmeltPinnacle;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Auto-Smelt II: Fortune's share where it makes more of a drop, such as ores. */
@Mixin(ApplyBonusCount.class)
public abstract class AutoSmeltBonusCountMixin {
    @Shadow
    @Final
    private Holder<Enchantment> enchantment;

    @WrapOperation(method = "run", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/loot/functions/ApplyBonusCount$Formula;calculateNewCount(Lnet/minecraft/util/RandomSource;II)I"))
    private int temper$addShare(@Coerce Object formula, RandomSource random, int count, int level, Operation<Integer> original,
            @Local(argsOnly = true) LootContext context) {
        int fortune = AutoSmeltPinnacle.fortuneLevel(enchantment, level, context.getOptional(LootContextParams.TOOL));
        if (fortune == 0) {
            return original.call(formula, random, count, level);
        }
        return AutoSmeltPinnacle.count((at, seed) -> original.call(formula, RandomSource.create(seed), count, at), fortune, random.nextInt(),
                random.nextFloat());
    }
}
