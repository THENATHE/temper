package com.thenathe.temper.leveling;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.thenathe.temper.leveling.Leveling.Standing;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

class LevelingTest {
    /** Level 2 costs 20 points, level 3 costs 30, and so on. */
    private static final IntUnaryOperator TEN_PER_LEVEL = level -> level * 10;

    @Test
    void durableItemsNeedMorePoints() {
        assertEquals(1, Leveling.itemFactor(59));
        assertEquals(2, Leveling.itemFactor(250));
        assertEquals(15, Leveling.itemFactor(1561));
        assertEquals(20, Leveling.itemFactor(2031));
        assertEquals(20 * 47, Leveling.pointsNeeded(20, 47));
        assertEquals(1, Leveling.pointsNeeded(0, 0));
        assertEquals(1410, Leveling.scaled(940, 100));
        assertEquals(2, Leveling.scaled(1, 100));
        assertEquals(945, Leveling.scaled(940, 67));
        assertEquals(1, Leveling.scaled(1, 10));
    }

    @Test
    void fasterGearNeedsFewerPoints() {
        assertEquals(15, Leveling.sped(29, 2));
        assertEquals(29, Leveling.sped(29, 1));
        assertEquals(1, Leveling.sped(1, 100));
    }

    @Test
    void pointsBelowTheCostAreKept() {
        assertEquals(new Standing(1, 19), Leveling.settle(1, 19, 5, TEN_PER_LEVEL));
    }

    @Test
    void whatIsLeftAfterALevelCarriesOver() {
        assertEquals(new Standing(2, 5), Leveling.settle(1, 25, 5, TEN_PER_LEVEL));
        assertEquals(new Standing(3, 1), Leveling.settle(1, 51, 5, TEN_PER_LEVEL));
    }

    @Test
    void nothingIsKeptAtOrAboveTheMaximum() {
        assertEquals(new Standing(3, 0), Leveling.settle(1, 5000, 3, TEN_PER_LEVEL));
        assertEquals(new Standing(5, 0), Leveling.settle(5, 100, 5, TEN_PER_LEVEL));
        assertEquals(new Standing(6, 0), Leveling.settle(6, 100, 5, TEN_PER_LEVEL));
    }

    @Test
    void combiningAddsPointsOnlyAtEqualLevels() {
        assertEquals(new Standing(2, 12), Leveling.combine(new Standing(2, 5), new Standing(2, 7)));
        assertEquals(new Standing(3, 1), Leveling.combine(new Standing(3, 1), new Standing(2, 19)));
        assertEquals(new Standing(3, 4), Leveling.combine(new Standing(0, 0), new Standing(3, 4)));
    }
}
