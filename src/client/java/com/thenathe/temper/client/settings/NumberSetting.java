package com.thenathe.temper.client.settings;

import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/**
 * A row for a number that is typed in, because a slider would be too coarse for it.
 *
 * @param getter the number as it is written in the field
 * @param setter takes what was typed; false, with nothing changed, if that isn't a number the setting can have
 */
public record NumberSetting(RowText text, RowRules rules, String defaultValue, Function<String, Component> format, Supplier<String> getter,
        Predicate<String> setter) implements PageRow, Described {
    public String value() {
        return getter.get();
    }

    public boolean set(String typed) {
        return editable() && setter.test(typed.trim());
    }

    @Override
    public Component valueText() {
        return format.apply(value());
    }

    @Override
    public boolean changed() {
        return !value().equals(defaultValue);
    }

    @Override
    public void reset() {
        set(defaultValue);
    }
}
