package com.thenathe.temper.pinnacle.behaviour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class AutoSmeltPinnacleTest {
    @Test
    void wholeSharesNeedNoLuck() {
        for (float roll : new float[] {0, 0.5F, Math.nextDown(1.0F)}) {
            assertEquals(2, AutoSmeltPinnacle.share(4, 50, roll));
            assertEquals(4, AutoSmeltPinnacle.share(4, 100, roll));
            assertEquals(0, AutoSmeltPinnacle.share(4, 0, roll));
        }
    }

    @Test
    void nothingExtraLeavesNothingToShare() {
        assertEquals(0, AutoSmeltPinnacle.share(0, 100, Math.nextDown(1.0F)));
        assertEquals(0, AutoSmeltPinnacle.share(-3, 100, Math.nextDown(1.0F)));
    }

    @Test
    void whatIsLeftOverComesOutRightInTheLongRun() {
        assertEquals(1, AutoSmeltPinnacle.share(3, 50, 0.49F));
        assertEquals(2, AutoSmeltPinnacle.share(3, 50, 0.51F));
        Random random = new Random(1);
        for (int percent : new int[] {10, 33, 50, 90}) {
            int rounds = 100_000;
            long total = 0;
            for (int i = 0; i < rounds; i++) {
                int share = AutoSmeltPinnacle.share(3, percent, random.nextFloat());
                assertTrue(share >= 0 && share <= 3);
                total += share;
            }
            assertEquals(3 * percent / 100.0, (double) total / rounds, 0.01);
        }
    }

    /** Every level adds one, so half of four levels is two, whatever the luck. */
    @Test
    void theSameLuckCountsWithAndWithoutFortune() {
        for (int seed = 0; seed < 1000; seed++) {
            int count = AutoSmeltPinnacle.count((level, luck) -> 10 + new Random(luck).nextInt(5) + level, 4, seed, 0);
            assertEquals(10 + new Random(seed).nextInt(5) + 2, count);
        }
    }
}
