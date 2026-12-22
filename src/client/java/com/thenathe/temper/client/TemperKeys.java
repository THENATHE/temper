package com.thenathe.temper.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.thenathe.temper.Temper;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;

/** Temper's keys, which also work over the items of an open screen. */
final class TemperKeys {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Temper.id("temper"));
    /** Shows enchantment progress in tooltips while it is held. */
    private static final KeyMapping SHOW_PROGRESS = register("show_progress", InputConstants.KEY_LCONTROL);
    private static final KeyMapping TOGGLE_PROGRESS = register("toggle_progress", InputConstants.UNKNOWN.getValue());
    private static final KeyMapping SWAP = register("swap_enchantment", InputConstants.KEY_Y);

    private TemperKeys() {
    }

    private static KeyMapping register(String name, int key) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.temper." + name, key, CATEGORY));
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TOGGLE_PROGRESS.consumeClick()) {
                toggleProgress(client);
            }
            while (SWAP.consumeClick()) {
                EnchantmentSwapping.swapHeld(client);
            }
        });
        // Key mappings don't hear about keys while a screen is open.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen<?> container) {
                ScreenKeyboardEvents.allowKeyPress(screen).register((opened, event) ->
                        event.repeat() || opened.isInputCaptured() || !press(client, container, key -> key.matches(event)));
                ScreenMouseEvents.allowMouseClick(screen).register((opened, event) ->
                        !press(client, container, key -> key.matchesMouse(event)));
            }
        });
    }

    /** Whether the key or button that was pressed over a screen is one of these and did something. */
    private static boolean press(Minecraft client, AbstractContainerScreen<?> screen, Predicate<KeyMapping> isPressed) {
        if (isPressed.test(TOGGLE_PROGRESS)) {
            toggleProgress(client);
            return true;
        }
        return isPressed.test(SWAP) && EnchantmentSwapping.swapUnderCursor(client, screen);
    }

    private static void toggleProgress(Minecraft client) {
        boolean shown = ClientSettings.get().toggleAlwaysShowProgress();
        client.gui.hud.setOverlayMessage(Component.translatable(shown ? "temper.progress.always" : "temper.progress.on_key"), false);
    }

    /** The keyboard is asked directly, because key mappings are let go while a screen is open. */
    static boolean isShowingProgress() {
        InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(SHOW_PROGRESS);
        boolean onKeyboard = !SHOW_PROGRESS.isUnbound() && bound.getType() == InputConstants.Type.KEYBOARD;
        return onKeyboard ? InputConstants.isKeyDown(bound.getValue()) : SHOW_PROGRESS.isDown();
    }

    static boolean canShowProgress() {
        return !SHOW_PROGRESS.isUnbound();
    }

    static Component progressKeyName() {
        return SHOW_PROGRESS.getTranslatedKeyMessage();
    }

    static boolean canSwap() {
        return !SWAP.isUnbound();
    }

    static Component swapKeyName() {
        return SWAP.getTranslatedKeyMessage();
    }
}
