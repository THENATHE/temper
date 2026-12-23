package com.thenathe.temper.ranged;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BowDrawTest {
    @Test
    void nothingChangesWithoutQuickCharge() {
        assertEquals(13, BowDraw.scale(13, 1.25F));
    }

    @Test
    void eachLevelTakesAFifthOffTheDraw() {
        assertEquals(20, BowDraw.scale(16, 1.0F));
        assertEquals(20, BowDraw.scale(12, 0.75F));
        assertEquals(20, BowDraw.scale(8, 0.5F));
        assertEquals(20, BowDraw.scale(4, 0.25F));
    }

    @Test
    void aBowThatNeedsNoTimeStillWorks() {
        assertEquals(20, BowDraw.scale(1, 0.0F));
    }
}
