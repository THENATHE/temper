package com.thenathe.temper.mixin;

import com.thenathe.temper.curse.CurseBargain;
import com.thenathe.temper.curse.Curses;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An item that refuses repairs doesn't take in another of its kind. Materials are refused where they are looked up. */
@Mixin(AnvilMenu.class)
public abstract class CursedAnvilMixin extends ItemCombinerMenu {
    @Shadow
    @Final
    private DataSlot cost;

    protected CursedAnvilMixin(@Nullable MenuType<?> type, int containerId, Inventory inventory, ContainerLevelAccess access,
            ItemCombinerMenuSlotDefinition slots) {
        super(type, containerId, inventory, access, slots);
    }

    @Inject(method = "createResult", at = @At("RETURN"))
    private void temper$combineCursed(CallbackInfo callback) {
        ItemStack input = inputSlots.getItem(0);
        ItemStack addition = inputSlots.getItem(1);
        ItemStack result = resultSlots.getItem(0);
        if (result.isEmpty() || !ItemStack.isSameItem(input, addition)) {
            return;
        }
        if (input.isDamageableItem() && Curses.refusesRepair(input)) {
            resultSlots.setItem(0, ItemStack.EMPTY);
            cost.set(0);
        } else {
            CurseBargain.passOn(input, addition, result);
        }
    }
}
