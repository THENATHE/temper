package com.thenathe.temper.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.sdl.SDLMouse;

/** Temper's keys, which also work over the items of an open screen. */
final class TemperKeys {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Temper.id("temper"));
    /** Shows enchantment progress in tooltips while it is held. */
    private static final KeyMapping SHOW_PROGRESS = register("show_progress", InputConstants.KEY_LCONTROL);
    /** Shows what enchantments do while it is held, or hides it, as the player likes. */
    private static final KeyMapping SHOW_DESCRIPTIONS = register("show_descriptions", InputConstants.KEY_LALT);
    private static final KeyMapping SETTINGS = register("settings", InputConstants.UNKNOWN.getValue());
    private static final KeyMapping TOGGLE_PROGRESS = register("toggle_progress", InputConstants.UNKNOWN.getValue());
    private static final KeyMapping SWAP = register("swap_enchantment", InputConstants.KEY_Y);

    /** Whether the swap key has done its work and is still down. The game repeats a held key, which must not do it again. */
    private static boolean swapSpent;

    private TemperKeys() {
    }

    private static KeyMapping register(String name, int key) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.temper." + name, key, CATEGORY));
    }

    static List<KeyMapping> all() {
        return List.of(SHOW_PROGRESS, SHOW_DESCRIPTIONS, SWAP, TOGGLE_PROGRESS, SETTINGS);
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TOGGLE_PROGRESS.consumeClick()) {
                toggleProgress(client);
            }
            if (isPressedByAnotherMod(SHOW_PROGRESS)) {
                toggleProgress(client);
            }
            if (isPressedByAnotherMod(SHOW_DESCRIPTIONS)) {
                toggleDescriptions(client);
            }
            while (SETTINGS.consumeClick()) {
                client.gui.setScreen(TemperSettings.create(null));
            }
            swapSpent = swapSpent && isDown(SWAP);
            while (SWAP.consumeClick()) {
                // Another mod can press this key too, and then it isn't down.
                if (!swapSpent && client.gui.screen() == null) {
                    EnchantmentSwapping.swapHeld(client, isDown(SWAP));
                    waitForSwapRelease();
                }
            }
        });
        // Key mappings don't hear about keys while a screen is open.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                ScreenKeyboardEvents.afterKeyPress(screen).register((opened, event) -> {
                    if (SETTINGS.matches(event)) {
                        client.gui.setScreen(TemperSettings.create(opened));
                    }
                });
            }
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

    static void waitForSwapRelease() {
        swapSpent = true;
    }

    /**
     * Whether another mod, such as a wheel of keys, has just pressed a key that is meant to be held. It lets go before a
     * tooltip can show, so the press switches what holding the key would have shown. A real tap is over or still down by now.
     */
    private static boolean isPressedByAnotherMod(KeyMapping key) {
        boolean pressed = false;
        while (key.consumeClick()) {
            pressed = true;
        }
        return pressed && key.isDown() && !isDown(key);
    }

    private static void toggleProgress(Minecraft client) {
        if (TemperConfig.get(Settings.ALWAYS_SHOW_PROGRESS)) {
            client.gui.hud.setOverlayMessage(Component.translatable("temper.progress.for_everyone"), false);
            return;
        }
        boolean shown = ClientSettings.get().toggleAlwaysShowProgress();
        client.gui.hud.setOverlayMessage(Component.translatable(shown ? "temper.progress.always" : "temper.progress.on_key"), false);
    }

    private static void toggleDescriptions(Minecraft client) {
        boolean shown = ClientSettings.get().toggleAlwaysShowDescriptions();
        client.gui.hud.setOverlayMessage(Component.translatable(shown ? "temper.descriptions.always" : "temper.descriptions.on_key"), false);
    }

    /** The keyboard is asked directly, because key mappings are let go while a screen is open. */
    private static boolean isHeld(KeyMapping key) {
        InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(key);
        boolean onKeyboard = !key.isUnbound() && bound.getType() == InputConstants.Type.KEYBOARD;
        return onKeyboard ? InputConstants.isKeyDown(bound.getValue()) : key.isDown();
    }

    /** Whether the player is really holding the key or mouse button, whatever the key mapping was told. */
    private static boolean isDown(KeyMapping key) {
        InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(key);
        if (key.isUnbound()) {
            return false;
        }
        if (bound.getType() == InputConstants.Type.MOUSE) {
            return (SDLMouse.SDL_GetMouseState(null, null) & 1 << bound.getValue() - 1) != 0;
        }
        return InputConstants.isKeyDown(bound.getValue());
    }

    static boolean isShowingProgress() {
        return isHeld(SHOW_PROGRESS);
    }

    static boolean isHoldingDescriptions() {
        return isHeld(SHOW_DESCRIPTIONS);
    }

    static boolean canShowDescriptions() {
        return !SHOW_DESCRIPTIONS.isUnbound();
    }

    static Component descriptionsKeyName() {
        return SHOW_DESCRIPTIONS.getTranslatedKeyMessage();
    }

    static boolean canShowProgress() {
        return !SHOW_PROGRESS.isUnbound();
    }

    static Component progressKeyName() {
        return SHOW_PROGRESS.getTranslatedKeyMessage();
    }

    static InputConstants.Key swapKey() {
        return KeyMappingHelper.getBoundKeyOf(SWAP);
    }

    static boolean canSwap() {
        return !SWAP.isUnbound();
    }

    static Component swapKeyName() {
        return SWAP.getTranslatedKeyMessage();
    }
}
