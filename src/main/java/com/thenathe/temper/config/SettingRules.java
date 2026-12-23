package com.thenathe.temper.config;

import com.thenathe.temper.durability.MendingMode;
import org.jspecify.annotations.Nullable;

/** Settings that don't go together. */
final class SettingRules {
    private SettingRules() {
    }

    /** What doesn't go together in these values, or null. */
    static @Nullable String contradiction(SettingValues values) {
        MendingMode mending = values.get(Settings.MENDING);
        if (values.get(Settings.BROKEN_FOR_ALL) && mending.keepsBroken()) {
            return "broken_for_all can only be on while mending is vanilla or off, and not while it is " + mending.key();
        }
        return null;
    }
}
