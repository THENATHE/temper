package com.thenathe.temper.durability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class PvpArmorWearTest {
    @Test
    void aFifthOfTheWearGetsThrough() {
        int wear = PvpArmorWear.wear(10_000, RandomSource.create(7));
        assertTrue(wear > 1800 && wear < 2200, "wear " + wear);
        assertEquals(0, PvpArmorWear.wear(0, RandomSource.create(7)));
    }
}
