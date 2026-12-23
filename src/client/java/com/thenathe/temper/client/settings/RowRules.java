package com.thenathe.temper.client.settings;

import java.util.function.BooleanSupplier;

/**
 * What goes for a settings row besides its value.
 *
 * @param editable whether the player may change it right now
 * @param appliesLater whether a change only takes hold once the world is loaded again
 * @param waiting whether there is such a change at the moment
 */
public record RowRules(BooleanSupplier editable, boolean appliesLater, BooleanSupplier waiting) {
    public static final RowRules FREE = new RowRules(() -> true, false, () -> false);
}
