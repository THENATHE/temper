package com.thenathe.temper.mixin;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.durability.DisabledEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Books are always level I, so the creative inventory lists each enchantment once. */
@Mixin(CreativeModeTabs.class)
public abstract class CreativeModeTabsMixin {
    @Inject(method = "generateEnchantmentBookTypesOnlyMaxLevel", at = @At("HEAD"), cancellable = true)
    private static void temper$listOnce(CreativeModeTab.Output output, HolderLookup<Enchantment> enchantments,
            CreativeModeTab.TabVisibility visibility, CallbackInfo callback) {
        enchantments.listElements().forEach(enchantment -> temper$addBook(output, enchantment, enchantment.value().getMaxLevel(), visibility));
        callback.cancel();
    }

    @Inject(method = "generateEnchantmentBookTypesAllLevels", at = @At("HEAD"), cancellable = true)
    private static void temper$listOnceInSearch(CreativeModeTab.Output output, HolderLookup<Enchantment> enchantments,
            CreativeModeTab.TabVisibility visibility, CallbackInfo callback) {
        enchantments.listElements().forEach(enchantment -> {
            int highest = enchantment.is(TemperTags.KEEPS_VANILLA_LEVELS) ? enchantment.value().getMaxLevel() : 1;
            for (int level = 1; level <= highest; level++) {
                temper$addBook(output, enchantment, level, visibility);
            }
        });
        callback.cancel();
    }

    @Unique
    private static void temper$addBook(CreativeModeTab.Output output, Holder<Enchantment> enchantment, int level,
            CreativeModeTab.TabVisibility visibility) {
        if (!DisabledEnchantments.isDisabled(enchantment)) {
            output.accept(EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, level)), visibility);
        }
    }
}
