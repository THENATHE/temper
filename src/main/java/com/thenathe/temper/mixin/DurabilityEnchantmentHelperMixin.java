package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.thenathe.temper.durability.NeverWears;
import com.thenathe.temper.durability.PvpArmorWear;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A full repair as an item stops wearing, and what players still wear off armour that has. */
@Mixin(EnchantmentHelper.class)
public abstract class DurabilityEnchantmentHelperMixin {
    @WrapMethod(method = "updateEnchantments")
    private static ItemEnchantments temper$repairAfterUpdate(ItemStack stack, Consumer<ItemEnchantments.Mutable> consumer,
            Operation<ItemEnchantments> original) {
        boolean before = NeverWears.appliesTo(stack);
        ItemEnchantments enchantments = original.call(stack, consumer);
        if (!before) {
            NeverWears.repairFully(stack);
        }
        return enchantments;
    }

    @WrapMethod(method = "setEnchantments")
    private static void temper$repairAfterSet(ItemStack stack, ItemEnchantments enchantments, Operation<Void> original) {
        boolean before = NeverWears.appliesTo(stack);
        original.call(stack, enchantments);
        if (!before) {
            NeverWears.repairFully(stack);
        }
    }

    @ModifyReturnValue(method = "processDurabilityChange", at = @At("RETURN"))
    private static int temper$wearArmorInFights(int wear, ServerLevel level, ItemStack stack, int amount) {
        return PvpArmorWear.isWearing(stack) ? PvpArmorWear.wear(amount, level.getRandom()) : wear;
    }
}
