package com.thenathe.temper.mixin;

import com.thenathe.temper.durability.NeverWears;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
public abstract class DurabilityItemStackMixin {
    /** Reaches everything that is carried or worn, so also what was worn before Temper came or before the world was last left. */
    @Inject(method = "inventoryTick", at = @At("TAIL"))
    private void temper$repairIfItNeverWears(Level level, Entity owner, @Nullable EquipmentSlot slot, CallbackInfo callback) {
        if (!level.isClientSide()) {
            NeverWears.repairCarried((ItemStack) (Object) this);
        }
    }
}
