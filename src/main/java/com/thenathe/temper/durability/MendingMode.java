package com.thenathe.temper.durability;

import java.util.Locale;

/** What the Mending enchantment does. */
public enum MendingMode {
    /** Can't be obtained, and does nothing on items that already have it. */
    OFF,
    /** Repairs with experience, as in vanilla. */
    VANILLA,
    /** Doesn't repair, but the item stays in place at zero durability until it is repaired. */
    KEEPS,
    /** As {@link #KEEPS}; level II, which only a pinnacle upgrade gives, also repairs with experience as in vanilla. */
    PINNACLE,
    /** As {@link #KEEPS}; anvil repairs bring it to II, which also repairs a little with experience, and an upgrade to III. */
    GROWS;

    /** The highest level Mending reaches without an upgrade in {@link #GROWS}. */
    public static final int GROWN_LEVEL = 2;
    private static final float SHARE_WHEN_GROWN = 0.1F;

    /** Whether an item with Mending stays when it runs out of durability. */
    public boolean keepsBroken() {
        return this == KEEPS || hasLevels();
    }

    /** Whether Mending has levels above I that mean something, and a pinnacle upgrade may raise it. */
    public boolean hasLevels() {
        return this == PINNACLE || this == GROWS;
    }

    /** How much experience repairs, as a share of what it does in vanilla. */
    public float experienceShare(int level) {
        return switch (this) {
            case OFF, KEEPS -> 0;
            case VANILLA -> level > 0 ? 1 : 0;
            case PINNACLE -> level > 1 ? 1 : 0;
            case GROWS -> level > GROWN_LEVEL ? 1 : level == GROWN_LEVEL ? SHARE_WHEN_GROWN : 0;
        };
    }

    /** The name in the settings file and the command. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
