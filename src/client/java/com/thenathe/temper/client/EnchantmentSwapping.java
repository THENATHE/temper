package com.thenathe.temper.client;

import com.thenathe.temper.client.mixin.AbstractContainerScreenAccessor;
import com.thenathe.temper.network.TemperNetworking.SwapEnchantmentPayload;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

/** What the swap key does: asks the server for a swap, after letting the player choose if there is more than one. */
final class EnchantmentSwapping {
    private static final int NO_SLOT = -2;

    private EnchantmentSwapping() {
    }

    static void swapHeld(Minecraft client) {
        if (client.player == null || client.player.isSpectator() || !EnchantmentSwaps.areOn()) {
            return;
        }
        if (!swap(client, null, client.player.getMainHandItem(), 0, EnchantmentSwaps.HELD)) {
            client.gui.hud.setOverlayMessage(Component.translatable("temper.swap.nothing"), false);
        }
    }

    /** False if there is nothing to swap under the cursor, so that the key can do something else. */
    static boolean swapUnderCursor(Minecraft client, AbstractContainerScreen<?> screen) {
        SlotWidget hovered = ((AbstractContainerScreenAccessor) screen).temper$hoveredSlot();
        if (hovered == null) {
            return false;
        }
        Slot slot = hovered.slot();
        boolean creative = screen instanceof CreativeModeInventoryScreen;
        int slotIndex = creative ? inventoryMenuSlot(client, (CreativeModeInventoryScreen) screen, slot) : slot.index;
        int containerId = creative ? client.player.inventoryMenu.containerId : screen.getMenu().containerId;
        return slotIndex != NO_SLOT && slot.allowModification(client.player) && swap(client, screen, slot.getItem(), containerId, slotIndex);
    }

    /** The creative screen has a menu of its own that the server knows nothing about. The server sees the ordinary inventory. */
    private static int inventoryMenuSlot(Minecraft client, CreativeModeInventoryScreen screen, Slot slot) {
        if (slot.container != client.player.getInventory()) {
            return NO_SLOT;
        }
        return screen.isInventoryOpen() ? slot.getContainerSlot() : InventoryMenu.USE_ROW_SLOT_START + slot.getContainerSlot();
    }

    private static boolean swap(Minecraft client, @Nullable Screen screen, ItemStack stack, int containerId, int slot) {
        List<Holder<Enchantment>> choices = EnchantmentSwaps.choices(stack, client.player.registryAccess());
        if (choices.isEmpty() || !ClientPlayNetworking.canSend(SwapEnchantmentPayload.TYPE)) {
            return false;
        }
        Consumer<Holder<Enchantment>> send = enchantment ->
                ClientPlayNetworking.send(new SwapEnchantmentPayload(containerId, slot, enchantment));
        if (choices.size() == 1) {
            send.accept(choices.getFirst());
        } else {
            client.gui.setScreen(new SwapScreen(screen, client.player, stack, choices, send));
        }
        return true;
    }
}
