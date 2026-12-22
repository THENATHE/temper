package com.thenathe.temper.durability;

import java.util.Locale;

/** What the Mending enchantment does. */
public enum MendingMode {
    /** Can't be obtained, and does nothing on items that already have it. */
    OFF,
    /** Repairs with experience, as in vanilla. */
    VANILLA,
    /** Doesn't repair, but the item stays in place at zero durability until it is repaired. */
    KEEPS;

    /** The name in the settings file and the command. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
