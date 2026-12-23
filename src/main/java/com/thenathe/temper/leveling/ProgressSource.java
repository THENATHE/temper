package com.thenathe.temper.leveling;

/** What brings an enchantment towards its next level. */
public enum ProgressSource {
    /** Every use that costs the item durability. */
    WEAR,
    /** Only what the enchantment is there for, see {@link com.thenathe.temper.deeds.DeedRules}. */
    DEEDS,
    BOTH
}
