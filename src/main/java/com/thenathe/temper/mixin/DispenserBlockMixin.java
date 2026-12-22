package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.durability.BrokenItems;
import java.util.List;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DispenserBlock.class)
public abstract class DispenserBlockMixin {
    @ModifyReturnValue(method = "getDispenseMethods", at = @At("RETURN"))
    private List<DispenseBehavior> temper$dropBrokenTools(List<DispenseBehavior> behaviors, ServerLevel level, ItemStack stack) {
        return BrokenItems.isBroken(stack) ? List.of(DropItemDispenseBehavior.INSTANCE) : behaviors;
    }
}
