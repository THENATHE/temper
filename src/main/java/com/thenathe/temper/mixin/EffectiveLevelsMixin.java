package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.enchantment.EffectiveLevels;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Everything in the game that applies enchantments gets their levels from here. */
@Mixin(EnchantmentHelper.class)
public abstract class EffectiveLevelsMixin {
    @ModifyReturnValue(method = "getItemEnchantmentLevel", at = @At("RETURN"))
    private static int temper$effectiveLevel(int level, Holder<Enchantment> enchantment, ItemInstance piece) {
        return level > 0 ? EffectiveLevels.of(enchantment, piece, level) : level;
    }

    @WrapOperation(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;accept(Lnet/minecraft/core/Holder;I)V"))
    private static void temper$visitAtEffectiveLevel(EnchantmentHelper.EnchantmentVisitor visitor, Holder<Enchantment> enchantment, int level,
            Operation<Void> original, @Local(argsOnly = true) ItemStack piece) {
        int effective = EffectiveLevels.of(enchantment, piece, level);
        if (effective > 0) {
            original.call(visitor, enchantment, effective);
        }
    }

    @WrapOperation(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;"
                    + "accept(Lnet/minecraft/core/Holder;ILnet/minecraft/world/item/enchantment/EnchantedItemInUse;)V"))
    private static void temper$visitWornAtEffectiveLevel(EnchantmentHelper.EnchantmentInSlotVisitor visitor, Holder<Enchantment> enchantment, int level,
            EnchantedItemInUse item, Operation<Void> original, @Local(argsOnly = true) ItemStack piece) {
        int effective = EffectiveLevels.of(enchantment, piece, level);
        if (effective > 0) {
            original.call(visitor, enchantment, effective, item);
        }
    }

    @ModifyExpressionValue(method = "hasTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Holder;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean temper$noTagWhenSwitchedOff(boolean hasTag, @Local Holder<Enchantment> enchantment) {
        return hasTag && !CustomEnchantments.isSwitchedOff(enchantment);
    }

    /** One that is switched off while it is worn must still end what it started. A broken item ends all of its own elsewhere. */
    @Inject(method = "stopLocationBasedEffects(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V",
            at = @At("HEAD"))
    private static void temper$stopEffectsOfSwitchedOff(ItemStack stack, LivingEntity entity, EquipmentSlot slot, CallbackInfo callback) {
        if (BrokenItems.isBroken(stack)) {
            return;
        }
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            Enchantment enchantment = entry.getKey().value();
            if (CustomEnchantments.isSwitchedOff(entry.getKey()) && enchantment.matchingSlot(slot)) {
                enchantment.stopLocationBasedEffects(entry.getIntValue(), new EnchantedItemInUse(stack, slot, entity), entity);
            }
        }
    }

    /** What creatures' gear, traders' gear and the game's own table choose from. */
    @ModifyVariable(method = "getAvailableEnchantmentResults", at = @At("HEAD"), argsOnly = true)
    private static Stream<Holder<Enchantment>> temper$withoutDisabled(Stream<Holder<Enchantment>> source) {
        return source.filter(enchantment -> !DisabledEnchantments.isDisabled(enchantment));
    }
}
