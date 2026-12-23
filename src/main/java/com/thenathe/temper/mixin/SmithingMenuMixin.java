package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.advancement.TemperTriggers;
import com.thenathe.temper.gilded.GildedUpgrade;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.station.CurseCleanser;
import com.thenathe.temper.station.StationSlots;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LevelEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pinnacle upgrades being settled, and the curse cleanser: a cursed item and an amethyst shard without a template. */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin extends ItemCombinerMenu {
    /** Whether the result shown is a cleansed item. */
    @Unique
    private boolean temper$cleansing;

    protected SmithingMenuMixin(@Nullable MenuType<?> type, int containerId, Inventory inventory, ContainerLevelAccess access,
            ItemCombinerMenuSlotDefinition slots) {
        super(type, containerId, inventory, access, slots);
    }

    @Unique
    private boolean temper$canCleanse(ItemStack stack) {
        return CurseCleanser.isOn() && CurseCleanser.isCursed(stack, player.registryAccess());
    }

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void temper$acceptCursedItems(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo callback) {
        slots.set(SmithingMenu.BASE_SLOT, StationSlots.input(slots.get(SmithingMenu.BASE_SLOT), this::temper$canCleanse));
        slots.set(SmithingMenu.ADDITIONAL_SLOT, StationSlots.input(slots.get(SmithingMenu.ADDITIONAL_SLOT),
                stack -> CurseCleanser.isOn() && CurseCleanser.isShard(stack)));
    }

    @ModifyReturnValue(method = "canMoveIntoInputSlots", at = @At("RETURN"))
    private boolean temper$moveCursedItems(boolean allowed, ItemStack stack) {
        return allowed || temper$canCleanse(stack) && !getSlot(SmithingMenu.BASE_SLOT).hasItem()
                || CurseCleanser.isOn() && CurseCleanser.isShard(stack) && !getSlot(SmithingMenu.ADDITIONAL_SLOT).hasItem();
    }

    /** Only where no recipe has a result, so a data pack's recipe without a template comes first. */
    @Inject(method = "createResult", at = @At("TAIL"))
    private void temper$cleanse(CallbackInfo callback) {
        ItemStack base = inputSlots.getItem(SmithingMenu.BASE_SLOT);
        temper$cleansing = CurseCleanser.isOn() && resultSlots.getItem(0).isEmpty() && inputSlots.getItem(SmithingMenu.TEMPLATE_SLOT).isEmpty()
                && CurseCleanser.applies(base, inputSlots.getItem(SmithingMenu.ADDITIONAL_SLOT), player.registryAccess());
        if (temper$cleansing) {
            resultSlots.setItem(0, CurseCleanser.cleanse(base, player.registryAccess()));
        }
    }

    /** Picking the item up, swapping it into a slot and throwing it all end here, with the item itself. */
    @Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
    private void temper$settle(Player player, ItemStack carried, CallbackInfo callback) {
        if (temper$cleansing) {
            carried.onCraftedBy(player, carried.getCount());
            CurseCleanser.payFor(inputSlots, SmithingMenu.BASE_SLOT, SmithingMenu.ADDITIONAL_SLOT, player);
            access.execute((level, pos) -> level.levelEvent(LevelEvent.SOUND_SMITHING_TABLE_USED, pos, 0));
            callback.cancel();
        } else if (player instanceof ServerPlayer serverPlayer) {
            Pinnacle.complete(serverPlayer, carried);
            if (inputSlots.getItem(SmithingMenu.TEMPLATE_SLOT).is(GildedUpgrade.TEMPLATE)) {
                TemperTriggers.GILDED.trigger(serverPlayer, 1);
            }
        }
    }
}
