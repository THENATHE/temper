package com.thenathe.temper.client.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/**
 * A row holding a list of short strings, such as item ids, shown as removable chips.
 *
 * @param setter takes the new list; false, with nothing changed, if something in it makes no sense
 */
public record TextListSetting(RowText text, RowRules rules, Component placeholder, List<String> defaults, Supplier<List<String>> getter,
        Predicate<List<String>> setter) implements PageRow, Described {
    public List<String> values() {
        return getter.get();
    }

    /** Adds a value that isn't in the list yet; returns whether anything was added. */
    public boolean add(String value) {
        String trimmed = value.trim();
        if (trimmed.isEmpty() || values().contains(trimmed)) {
            return false;
        }
        List<String> next = new ArrayList<>(values());
        next.add(trimmed);
        return set(next);
    }

    public void remove(String value) {
        List<String> next = new ArrayList<>(values());
        next.remove(value);
        set(next);
    }

    private boolean set(List<String> values) {
        return editable() && setter.test(values);
    }

    @Override
    public Component valueText() {
        return Component.translatable("temper.settings.list.count", values().size());
    }

    @Override
    public boolean changed() {
        return !values().equals(defaults);
    }

    @Override
    public void reset() {
        set(defaults);
    }
}
