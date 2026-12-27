package com.thenathe.temper.client;

import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.client.mixin.AbstractContainerScreenAccessor;
import com.thenathe.temper.client.wheel.ChooserMenuScreen;
import com.thenathe.temper.client.wheel.ChooserOption;
import com.thenathe.temper.client.wheel.ChooserScreen;
import com.thenathe.temper.network.TemperNetworking.SwapEnchantmentPayload;
import com.thenathe.temper.network.TemperNetworking.SwitchOffEnchantmentPayload;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.swapping.EnchantmentSwaps.Entry;
import com.thenathe.temper.swapping.EnchantmentSwaps.State;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

/**
 * What the swap key does. Where enchantments can be switched off, it shows all of an item's and changes the chosen one.
 * Otherwise it shows those that can take each other's place, or swaps at once if there is only one to swap in.
 */
final class EnchantmentSwapping {
    private static final int NO_SLOT = -2;

    private EnchantmentSwapping() {
    }

    static void swapHeld(Minecraft client, boolean keyHeld) {
        if (client.player == null || client.player.isSpectator() || !EnchantmentSwaps.areOn() && !EnchantmentSwaps.canSwitchOff()) {
            return;
        }
        if (!swap(client, null, client.player.getMainHandItem(), 0, EnchantmentSwaps.HELD, keyHeld)) {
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
        return slotIndex != NO_SLOT && slot.allowModification(client.player) && swap(client, screen, slot.getItem(), containerId, slotIndex, true);
    }

    /** The creative screen has a menu of its own that the server knows nothing about. The server sees the ordinary inventory. */
    private static int inventoryMenuSlot(Minecraft client, CreativeModeInventoryScreen screen, Slot slot) {
        if (slot.container != client.player.getInventory()) {
            return NO_SLOT;
        }
        return screen.isInventoryOpen() ? slot.getContainerSlot() : InventoryMenu.USE_ROW_SLOT_START + slot.getContainerSlot();
    }

    private static boolean swap(Minecraft client, @Nullable Screen screen, ItemStack stack, int containerId, int slot, boolean keyHeld) {
        if (!ClientPlayNetworking.canSend(SwapEnchantmentPayload.TYPE)) {
            return false;
        }
        HolderLookup.Provider registries = client.player.registryAccess();
        boolean canSwitchOff = EnchantmentSwaps.canSwitchOff() && ClientPlayNetworking.canSend(SwitchOffEnchantmentPayload.TYPE);
        List<Entry> entries = EnchantmentSwaps.entries(stack, registries);
        List<Entry> sleeping = entries.stream().filter(entry -> entry.state() != State.ON && entry.canChange()).toList();
        if (sleeping.isEmpty() && !(canSwitchOff && entries.stream().anyMatch(Entry::canChange))) {
            return false;
        }
        if (!canSwitchOff && sleeping.size() == 1) {
            change(sleeping.getFirst(), containerId, slot);
            return true;
        }
        List<Entry> shown = EnchantmentSwaps.rivalsTogether(canSwitchOff ? entries : entries.stream()
                .filter(entry -> sleeping.contains(entry) || sleeping.stream().anyMatch(other -> excludes(stack, other, entry, registries)))
                .toList());
        List<ChooserOption> options = shown.stream().map(entry -> option(stack, entry, shown, canSwitchOff, registries)).toList();
        Component title = Component.translatable("temper.swap.title");
        IntConsumer onChosen = index -> change(shown.get(index), containerId, slot);
        if (ClientSettings.get().swapChooser() == SwapChooser.MENU) {
            client.gui.setScreen(new ChooserMenuScreen(title, stack.getStyledHoverName(), screen, options, TemperKeys.swapKey(), onChosen,
                    TemperKeys::waitForSwapRelease));
        } else {
            new ChooserScreen(title, screen, options, TemperKeys.swapKey(), keyHeld, onChosen, TemperKeys::waitForSwapRelease).open();
        }
        return true;
    }

    private static boolean excludes(ItemStack stack, Entry chosen, Entry other, HolderLookup.Provider registries) {
        return EnchantmentSwaps.excludedBy(stack, chosen.enchantment(), registries).contains(other.enchantment());
    }

    private static void change(Entry entry, int containerId, int slot) {
        if (entry.state() == State.ON) {
            ClientPlayNetworking.send(new SwitchOffEnchantmentPayload(containerId, slot, entry.enchantment()));
        } else {
            ClientPlayNetworking.send(new SwapEnchantmentPayload(containerId, slot, entry.enchantment()));
        }
    }

    private static ChooserOption option(ItemStack stack, Entry entry, List<Entry> shown, boolean canSwitchOff, HolderLookup.Provider registries) {
        ChooserOption.Mark mark = switch (entry.state()) {
            case ON -> ChooserOption.Mark.ON;
            case OFF -> ChooserOption.Mark.OFF;
            case RESTING -> ChooserOption.Mark.RESTING;
        };
        boolean canChoose = entry.canChange() && (entry.state() != State.ON || canSwitchOff);
        Component name = EnchantmentNames.full(stack, entry.enchantment(), entry.level());
        Set<Integer> rivals = IntStream.range(0, shown.size())
                .filter(index -> EnchantmentSwaps.excludeEachOther(entry.enchantment(), shown.get(index).enchantment()))
                .boxed().collect(Collectors.toUnmodifiableSet());
        boolean canBeReplaced = rivals.stream().map(shown::get).anyMatch(rival -> rival.state() != State.ON && rival.canChange());
        Component effect = effect(stack, entry, canChoose, canBeReplaced, registries);
        List<Component> description = EnchantmentTooltips.explanation(stack, entry.enchantment(), entry.level());
        return new ChooserOption(name, mark, effect, description, canChoose, rivals);
    }

    private static Component effect(ItemStack stack, Entry entry, boolean canChoose, boolean canBeReplaced, HolderLookup.Provider registries) {
        if (entry.state() == State.ON) {
            if (canChoose) {
                return Component.translatable("temper.swap.switches_off");
            }
            if (entry.enchantment().is(EnchantmentTags.CURSE)) {
                return Component.translatable("temper.swap.curse");
            }
            boolean alwaysOn = EnchantmentSwaps.canSwitchOff() && entry.enchantment().is(TemperTags.ALWAYS_ON);
            return Component.translatable(!alwaysOn ? "temper.swap.active" : canBeReplaced ? "temper.swap.always_on.swap" : "temper.swap.always_on");
        }
        if (!canChoose) {
            return Component.translatable(EnchantmentSwaps.areOn() ? "temper.swap.stuck" : "temper.swap.swapping_off");
        }
        List<Holder<Enchantment>> excluded = EnchantmentSwaps.excludedBy(stack, entry.enchantment(), registries);
        return excluded.isEmpty() ? Component.translatable("temper.swap.switches_on")
                : Component.translatable("temper.swap.rests", EnchantmentTooltips.names(stack, excluded));
    }
}
