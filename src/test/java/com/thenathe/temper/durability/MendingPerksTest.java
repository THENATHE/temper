package com.thenathe.temper.durability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class MendingPerksTest {
    @Test
    void aPercentageIsAddedInWholePoints() {
        assertEquals(110, MendingPerks.withBonus(100, 10, 0.99F));
        assertEquals(160, MendingPerks.withBonus(100, 60, 0));
        assertEquals(3, MendingPerks.withBonus(3, 10, 0.69F));
        assertEquals(4, MendingPerks.withBonus(3, 10, 0.71F));
        assertEquals(Integer.MAX_VALUE, MendingPerks.withBonus(Integer.MAX_VALUE, 1000, 0));
    }

    @Test
    void smallOrbsGetTheirShareOverTime() {
        Random random = new Random(1);
        int total = 0;
        for (int i = 0; i < 10_000; i++) {
            total += MendingPerks.withBonus(3, 10, random.nextFloat());
        }
        assertTrue(total > 32_700 && total < 33_300, "30000 points with 10 percent more should be about 33000, not " + total);
    }

    @Test
    void aChanceOfNothingNeverSucceedsAndAHundredAlwaysDoes() {
        assertFalse(MendingPerks.succeeds(0, 0));
        assertTrue(MendingPerks.succeeds(100, Math.nextDown(1.0F)));
        assertTrue(MendingPerks.succeeds(25, 0.24F));
        assertFalse(MendingPerks.succeeds(25, 0.25F));
    }
}
