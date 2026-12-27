package com.thenathe.temper.mixin;

import com.thenathe.temper.advancement.TemperTriggers;
import com.thenathe.temper.gilded.GildedUpgrade;
import com.thenathe.temper.pinnacle.Pinnacle;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pinnacle and gilded upgrades being settled. */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin extends ItemCombinerMenu {
    protected SmithingMenuMixin(@Nullable MenuType<?> type, int containerId, Inventory inventory, ContainerLevelAccess access,
            ItemCombinerMenuSlotDefinition slots) {
        super(type, containerId, inventory, access, slots);
    }

    /** Picking the item up, swapping it into a slot and throwing it all end here, with the item itself. */
    @Inject(method = "onTake", at = @At("HEAD"))
    private void temper$settle(Player player, ItemStack carried, CallbackInfo callback) {
        if (player instanceof ServerPlayer serverPlayer) {
            Pinnacle.complete(serverPlayer, carried);
            if (inputSlots.getItem(SmithingMenu.TEMPLATE_SLOT).is(GildedUpgrade.TEMPLATE)) {
                TemperTriggers.GILDED.trigger(serverPlayer, 1);
            }
        }
    }
}
