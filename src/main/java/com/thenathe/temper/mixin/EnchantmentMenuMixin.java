package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.table.Shelves;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game's own table, used when players don't pick at it: wider shelves, and everything starts at level I. */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {
    @ModifyExpressionValue(method = "lambda$slotsChanged$0", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/level/block/EnchantingTableBlock;BOOKSHELF_OFFSETS:Ljava/util/List;"))
    private List<BlockPos> temper$widerShelves(List<BlockPos> vanilla) {
        return Shelves.offsets(vanilla);
    }

    @WrapOperation(method = {"lambda$slotsChanged$0", "lambda$clickMenuButton$0"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentInstance;level()I"))
    private int temper$startAtFirstLevel(EnchantmentInstance enchantment, Operation<Integer> original) {
        return enchantment.enchantment().is(TemperTags.KEEPS_VANILLA_LEVELS) ? original.call(enchantment) : 1;
    }
}
