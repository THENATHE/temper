package com.thenathe.temper.repair;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FieldRepairTest {
    @Test
    void theKitRestoresAShareAndNeverNothing() {
        assertEquals(780, RepairMath.partOf(1561, 50));
        assertEquals(1561, RepairMath.partOf(1561, 100));
        assertEquals(1, RepairMath.partOf(1, 50));
        assertEquals(1, RepairMath.partOf(30, 1));
    }

    @Test
    void salvageFallsWithWear() {
        assertEquals(4, RepairMath.shareLeft(8, 50, 528, 528));
        assertEquals(2, RepairMath.shareLeft(8, 50, 264, 528));
        assertEquals(0, RepairMath.shareLeft(8, 50, 0, 528));
        assertEquals(0, RepairMath.shareLeft(8, 0, 528, 528));
    }

    @Test
    void salvageNeverGivesMoreThanWentIn() {
        for (int pieces = 1; pieces <= 72; pieces++) {
            for (int left = 0; left <= 100; left++) {
                int share = RepairMath.shareLeft(pieces, 100, left, 100);
                assertTrue(share >= 0 && share <= pieces, pieces + " pieces with " + left + " left gave " + share);
            }
        }
    }

    @Test
    void levelsAreWorthWhatTheGameAsksForThem() {
        double sum = 0;
        for (int level = 0; level < 60; level++) {
            assertEquals(sum, Experience.forLevels(level), 0.001, "level " + level);
            sum += level >= 30 ? 112 + (level - 30) * 9 : level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
        }
    }

    @Test
    void onlyTheExperienceThatRepairedIsSpent() {
        assertEquals(20, Experience.spentOn(40, 40, 20));
        assertEquals(10, Experience.spentOn(20, 40, 20));
        assertEquals(1, Experience.spentOn(1, 40, 20));
        assertEquals(20, Experience.spentOn(0, 0, 20));
    }
}
