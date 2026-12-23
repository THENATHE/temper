package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.advancement.Milestones;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.MendingPerks;
import com.thenathe.temper.durability.MendingRepair;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
    @ModifyExpressionValue(method = "playerTouch", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ExperienceOrb;getValue()I"))
    private int temper$addPerk(int value, @Local(argsOnly = true) Player player) {
        return MendingPerks.experienceFor(player, value);
    }

    @WrapOperation(method = "repairPlayerItems", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;modifyDurabilityToRepairFromXp(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;I)I"))
    private int temper$repairByLevel(ServerLevel level, ItemStack stack, int experience, Operation<Integer> original) {
        return MendingRepair.durabilityFor(level, stack, experience, original.call(level, stack, experience));
    }

    /** Orbs repair a little at a time, so only what brings a broken item back is worth telling. */
    @WrapOperation(method = "repairPlayerItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;setDamageValue(I)V"))
    private void temper$noticeRestored(ItemStack stack, int damage, Operation<Void> original, @Local(argsOnly = true) ServerPlayer player) {
        boolean wasBroken = BrokenItems.isBroken(stack);
        original.call(stack, damage);
        if (wasBroken) {
            Milestones.repaired(player, stack, true);
        }
    }
}
