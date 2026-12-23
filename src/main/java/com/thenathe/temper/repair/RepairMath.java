package com.thenathe.temper.repair;

/** How anvil repair with materials adds up. */
public final class RepairMath {
    private RepairMath() {
    }

    /**
     * Durability one unit restores when {@code units} of them make a full repair. Rounded up, so that the last unit
     * covers what an uneven split would leave over.
     */
    public static int perUnit(int maxDurability, int units) {
        return Math.ceilDiv(maxDurability, Math.max(1, units));
    }

    /** Units it takes to undo {@code damage}. */
    public static int unitsFor(int damage, int maxDurability, int units) {
        return damage <= 0 ? 0 : Math.ceilDiv(damage, perUnit(maxDurability, units));
    }

    /** A percentage of some durability, but always at least one point. */
    public static int partOf(int durability, int percent) {
        return (int) Math.max(1, (long) durability * percent / 100);
    }

    /** What is left of some pieces of material in a worn item, rounded to the nearest piece and never more than went in. */
    public static int shareLeft(int pieces, int percent, int durabilityLeft, int maxDurability) {
        return (int) Math.min(pieces, Math.round((double) pieces * percent * durabilityLeft / (100.0 * maxDurability)));
    }
}
