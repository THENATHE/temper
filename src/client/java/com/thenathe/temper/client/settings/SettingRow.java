package com.thenathe.temper.client.settings;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * A settings row whose value is one int: a toggle is 0 or 1 and a choice an index. One shape keeps change tracking and
 * reset the same for every kind.
 *
 * @param choices the names of the values of a choice, and empty for the other kinds
 */
public record SettingRow(Kind kind, RowText text, RowRules rules, int defaultValue, int min, int max, List<Component> choices,
        IntFunction<Component> format, IntSupplier getter, IntConsumer setter) implements PageRow, Described {
    public enum Kind { TOGGLE, CHOICE, SLIDER }

    public static SettingRow toggle(RowText text, RowRules rules, boolean defaultValue, IntSupplier getter, IntConsumer setter) {
        return new SettingRow(Kind.TOGGLE, text, rules, defaultValue ? 1 : 0, 0, 1, List.of(),
                value -> value != 0 ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF, getter, setter);
    }

    public static SettingRow choice(RowText text, RowRules rules, int defaultValue, List<Component> choices, IntSupplier getter, IntConsumer setter) {
        return new SettingRow(Kind.CHOICE, text, rules, defaultValue, 0, choices.size() - 1, choices, choices::get, getter, setter);
    }

    public static SettingRow slider(RowText text, RowRules rules, int defaultValue, int min, int max, IntFunction<Component> format,
            IntSupplier getter, IntConsumer setter) {
        return new SettingRow(Kind.SLIDER, text, rules, defaultValue, min, max, List.of(), format, getter, setter);
    }

    @Override
    public Component valueText() {
        return format(value());
    }

    public int value() {
        return getter.getAsInt();
    }

    public void set(int value) {
        if (editable()) {
            setter.accept(Math.clamp(value, min, max));
        }
    }

    @Override
    public boolean changed() {
        return value() != defaultValue;
    }

    @Override
    public void reset() {
        set(defaultValue);
    }

    public Component format(int value) {
        return format.apply(value);
    }
}
