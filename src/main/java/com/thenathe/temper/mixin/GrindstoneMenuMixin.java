package com.thenathe.temper.mixin;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.curses.CleanserSlots;
import com.thenathe.temper.curses.CurseCleanser;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The curse cleanser, and resting enchantments coming off with the active ones. */
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin extends AbstractContainerMenu {
    @Shadow
    @Final
    private Container repairSlots;

    @Unique
    private Player temper$player;

    protected GrindstoneMenuMixin(@Nullable MenuType<?> type, int containerId) {
        super(type, containerId);
    }

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void temper$acceptShards(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo callback) {
        temper$player = inventory.player;
        for (int slot : new int[] {GrindstoneMenu.INPUT_SLOT, GrindstoneMenu.ADDITIONAL_SLOT}) {
            slots.set(slot, CleanserSlots.input(slots.get(slot)));
        }
        slots.set(GrindstoneMenu.RESULT_SLOT, CleanserSlots.result(slots.get(GrindstoneMenu.RESULT_SLOT), repairSlots, access));
    }

    /** After the head of the method, where Vanilla+ Features decides first and has to see every change of the inputs. */
    @Inject(method = "computeResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z", ordinal = 0), cancellable = true)
    private void temper$cleanse(ItemStack top, ItemStack bottom, CallbackInfoReturnable<ItemStack> callback) {
        if (CurseCleanser.isOn()) {
            CurseCleanser.find(top, bottom, temper$player.registryAccess()).ifPresent(match ->
                    callback.setReturnValue(CurseCleanser.cleanse(match.itemSlot() == 0 ? top : bottom, temper$player.registryAccess())));
        }
    }

    /** Curses are the only enchantments that survive a grindstone, and they are never at rest. */
    @Inject(method = "removeNonCursesFrom", at = @At("HEAD"))
    private void temper$removeResting(ItemStack item, CallbackInfoReturnable<ItemStack> callback) {
        item.remove(TemperComponents.RESTING_ENCHANTMENTS);
    }
}
