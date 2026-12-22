package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.loot.GuaranteedDrops;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobMixin {
    @Inject(method = "enchantSpawnedEquipment", at = @At("TAIL"))
    private void temper$guaranteeDrop(ServerLevelAccessor level, EquipmentSlot slot, RandomSource random, float chance,
            DifficultyInstance difficulty, CallbackInfo callback) {
        GuaranteedDrops.markIfWorthwhile((Mob) (Object) this, slot);
    }

    /** The gear a creature came with drops worn at random. As in vanilla, what that happens to wear out is lost. */
    @WrapOperation(method = "dropCustomDeathLoot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Mob;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private @Nullable ItemEntity temper$loseWornOutGear(Mob mob, ServerLevel level, ItemStack stack, Operation<ItemEntity> original,
            @Local(ordinal = 1) boolean preserved) {
        boolean isLost = !preserved && BrokenItems.isBroken(stack) && !BrokenItems.staysWhenBroken(stack);
        return isLost ? null : original.call(mob, level, stack);
    }
}
