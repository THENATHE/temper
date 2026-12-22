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
}
