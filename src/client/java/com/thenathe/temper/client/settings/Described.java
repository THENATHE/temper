package com.thenathe.temper.client.settings;

import java.util.List;
import net.minecraft.network.chat.Component;

/** Anything the description box can explain and the reset button can put back. */
public interface Described {
    RowText text();

    RowRules rules();

    /** The current value as shown after the name. */
    Component valueText();

    boolean changed();

    void reset();

    default Component label() {
        return text().label();
    }

    default Component description() {
        return text().description();
    }

    default List<Component> details() {
        return text().details();
    }

    default boolean editable() {
        return rules().editable().getAsBoolean();
    }

    /** What the search looks through: the name, and the details with the name in the settings file. */
    default String searchText() {
        StringBuilder text = new StringBuilder(label().getString());
        details().forEach(detail -> text.append(' ').append(detail.getString()));
        return text.toString();
    }
}
