package com.thenathe.temper.client.settings;

import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * What a settings row says.
 *
 * @param details smaller print under the description, such as the name in the settings file
 */
public record RowText(Component label, Component description, List<Component> details) {
    public static RowText of(String key) {
        String translation = "temper.settings.setting." + key;
        return new RowText(Component.translatable(translation), Component.translatable(translation + ".description"), List.of());
    }
}
