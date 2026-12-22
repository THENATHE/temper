package com.thenathe.temper.durability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class MendingRepairTest {
    @Test
    void eachModeRepairsWithExperienceFromItsOwnLevel() {
        float[][] shares = {
                {0, 0, 0, 0},
                {0, 1, 1, 1},
                {0, 0, 0, 0},
                {0, 0, 1, 1},
                {0, 0, 0.1F, 1}};
        for (MendingMode mode : MendingMode.values()) {
            for (int level = 0; level <= 3; level++) {
                assertEquals(shares[mode.ordinal()][level], mode.experienceShare(level), mode + " at level " + level);
            }
        }
        assertFalse(MendingMode.OFF.keepsBroken());
        assertFalse(MendingMode.VANILLA.keepsBroken());
        assertTrue(MendingMode.KEEPS.keepsBroken() && MendingMode.PINNACLE.keepsBroken() && MendingMode.GROWS.keepsBroken());
    }

    @Test
    void aTenthOfManySmallRepairsAddsUp() {
        assertEquals(20, MendingRepair.partOf(200, 0.1F, 0));
        assertEquals(0, MendingRepair.partOf(6, 0.1F, 0.39F));
        assertEquals(1, MendingRepair.partOf(6, 0.1F, 0.41F));
        Random random = new Random(1);
        int total = 0;
        for (int i = 0; i < 10_000; i++) {
            total += MendingRepair.partOf(6, 0.1F, random.nextFloat());
        }
        assertTrue(total > 5800 && total < 6200, "60000 points should become about 6000, not " + total);
    }

    @Test
    void growingTakesTheWholeDurabilityAsOftenAsTheSettingSays() {
        assertEquals(1561, MendingRepair.pointsToGrow(1561, 1));
        assertEquals(3122, MendingRepair.pointsToGrow(1561, 2));
        assertEquals(781, MendingRepair.pointsToGrow(1561, 0.5));
        assertEquals(1, MendingRepair.pointsToGrow(0, 1));
    }
}
