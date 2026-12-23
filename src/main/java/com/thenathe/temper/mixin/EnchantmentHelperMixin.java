package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.MendingRepair;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.providers.EnchantmentProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Broken items lose their enchantments' effects, and progress goes when its enchantment does. */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    @Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true)
    private static void temper$noLevelWhenBroken(Holder<Enchantment> enchantment, ItemInstance piece, CallbackInfoReturnable<Integer> callback) {
        if (piece instanceof ItemStack stack && BrokenItems.isBroken(stack)) {
            callback.setReturnValue(0);
        }
    }

    @Inject(method = "hasTag", at = @At("HEAD"), cancellable = true)
    private static void temper$noTagWhenBroken(ItemStack stack, TagKey<Enchantment> tag, CallbackInfoReturnable<Boolean> callback) {
        if (BrokenItems.isBroken(stack)) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V",
            at = @At("HEAD"), cancellable = true)
    private static void temper$noEffectWhenBroken(ItemStack piece, EnchantmentHelper.EnchantmentVisitor method, CallbackInfo callback) {
        if (BrokenItems.isBroken(piece)) {
            callback.cancel();
        }
    }

    @Inject(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
            at = @At("HEAD"), cancellable = true)
    private static void temper$noWornEffectWhenBroken(ItemStack piece, EquipmentSlot slot, LivingEntity owner,
            EnchantmentHelper.EnchantmentInSlotVisitor method, CallbackInfo callback) {
        if (BrokenItems.isBroken(piece)) {
            callback.cancel();
        }
    }

    /** An item that has just broken must still end what it started, such as Soul Speed's boost. */
    @Inject(method = "stopLocationBasedEffects(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V",
            at = @At("HEAD"))
    private static void temper$stopEffectsOfBroken(ItemStack stack, LivingEntity entity, EquipmentSlot slot, CallbackInfo callback) {
        if (!BrokenItems.isBroken(stack)) {
            return;
        }
        EnchantedItemInUse item = new EnchantedItemInUse(stack, slot, entity);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            Enchantment enchantment = entry.getKey().value();
            if (enchantment.matchingSlot(slot)) {
                enchantment.stopLocationBasedEffects(entry.getIntValue(), item, entity);
            }
        }
    }

    /** Experience only goes into gear whose Mending repairs with it, which depends on the mode and the level. */
    @ModifyExpressionValue(method = "getRandomItemWith", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/component/DataComponentMap;has(Lnet/minecraft/core/component/DataComponentType;)Z"))
    private static boolean temper$keepExperienceFromMending(boolean hasEffect, DataComponentType<?> effect,
            @Local Object2IntMap.Entry<Holder<Enchantment>> entry) {
        return hasEffect && (effect != EnchantmentEffectComponents.REPAIR_WITH_XP || !entry.getKey().is(Enchantments.MENDING)
                || MendingRepair.drawsExperience(entry.getIntValue()));
    }

    @Inject(method = "updateEnchantments", at = @At("TAIL"))
    private static void temper$forgetAfterUpdate(ItemStack stack, Consumer<ItemEnchantments.Mutable> consumer,
            CallbackInfoReturnable<ItemEnchantments> callback) {
        EnchantmentSwaps.mergeRepeated(stack);
        ItemProgress.forgetRemoved(stack);
    }

    @Inject(method = "setEnchantments", at = @At("TAIL"))
    private static void temper$forgetAfterSet(ItemStack stack, ItemEnchantments enchantments, CallbackInfo callback) {
        EnchantmentSwaps.mergeRepeated(stack);
        ItemProgress.forgetRemoved(stack);
    }

    @WrapMethod(method = "updateEnchantments")
    private static ItemEnchantments temper$settleAfterUpdate(ItemStack stack, Consumer<ItemEnchantments.Mutable> consumer,
            Operation<ItemEnchantments> original) {
        ItemEnchantments before = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments after = original.call(stack, consumer);
        EnchantmentSwaps.restSwitchedOff(stack, before);
        return after;
    }

    @WrapMethod(method = "setEnchantments")
    private static void temper$settleAfterSet(ItemStack stack, ItemEnchantments enchantments, Operation<Void> original) {
        ItemEnchantments before = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        original.call(stack, enchantments);
        EnchantmentSwaps.restSwitchedOff(stack, before);
    }

    @Inject(method = "enchantItemFromProvider", at = @At("TAIL"))
    private static void temper$addPastUse(ItemStack stack, HolderGetter.Provider registries, ResourceKey<EnchantmentProvider> provider,
            DifficultyInstance difficulty, RandomSource random, CallbackInfo callback) {
        ItemProgress.addPastUse(stack, random);
    }
}
