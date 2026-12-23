package com.thenathe.temper.curse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class CursedWearTest {
    @Test
    void anEvenAmountIsHalvedExactly() {
        RandomSource random = RandomSource.create(1);
        assertEquals(0, CursedWear.half(0, random));
        assertEquals(1, CursedWear.half(2, random));
        assertEquals(7, CursedWear.half(14, random));
    }

    @Test
    void anOddAmountComesOutRightInTheLongRun() {
        RandomSource random = RandomSource.create(1);
        int ofOne = 0;
        for (int i = 0; i < 10_000; i++) {
            ofOne += CursedWear.half(1, random);
            int ofFive = CursedWear.half(5, random);
            assertTrue(ofFive == 2 || ofFive == 3);
        }
        assertEquals(5_000, ofOne, 250);
    }
}
