package com.thenathe.temper.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.thenathe.temper.Temper;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

/** The key that shows enchantment progress in tooltips while it is held. */
final class ProgressKey {
    private static final KeyMapping KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.temper.show_progress",
            InputConstants.KEY_LCONTROL, KeyMapping.Category.register(Temper.id("temper"))));

    private ProgressKey() {
    }

    static void register() {
        // Loading the class registers the key.
    }

    /** Key mappings don't hear about keys while a screen is open, so the keyboard is asked directly. */
    static boolean isHeld() {
        InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(KEY);
        boolean onKeyboard = !KEY.isUnbound() && bound.getType() == InputConstants.Type.KEYBOARD;
        return onKeyboard ? InputConstants.isKeyDown(bound.getValue()) : KEY.isDown();
    }

    static boolean isBound() {
        return !KEY.isUnbound();
    }

    static Component name() {
        return KEY.getTranslatedKeyMessage();
    }
}
