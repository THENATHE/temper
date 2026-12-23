package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin {
    @WrapOperation(method = "fallOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/FarmlandBlock;turnToBaseBlock(Lnet/minecraft/world/entity/Entity;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void temper$landSoftly(FarmlandBlock farmland, Entity entity, BlockState state, Level level, BlockPos pos, Operation<Void> original) {
        if (!TemperConfig.get(Settings.FEATHER_FALLING_SPARES_FARMLAND) || !temper$hasFeatherFalling(entity, level)) {
            original.call(farmland, entity, state, level, pos);
        }
    }

    @Unique
    private static boolean temper$hasFeatherFalling(Entity entity, Level level) {
        Holder<Enchantment> featherFalling = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FEATHER_FALLING).orElse(null);
        return featherFalling != null && entity instanceof LivingEntity wearer && EnchantmentHelper.getEnchantmentLevel(featherFalling, wearer) > 0;
    }
}
