package com.thenathe.temper.repair;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class RepairOverrideTest {
    @Test
    void aLineOfTextGoesBothWays() {
        RepairOverride override = new RepairOverride("#minecraft:maces", "minecraft:breeze_rod", 2);
        assertEquals("#minecraft:maces = 2 x minecraft:breeze_rod", override.toText());
        assertEquals(override, RepairOverride.fromText(override.toText()));
    }

    @Test
    void theNumberCanBeLeftOut() {
        assertEquals(new RepairOverride("mace", "breeze_rod", 1), RepairOverride.fromText(" mace=breeze_rod "));
    }

    @Test
    void nonsenseIsNoRule() {
        assertNull(RepairOverride.fromText("mace"));
        assertNull(RepairOverride.fromText("mace = 0 x breeze_rod"));
        assertNull(RepairOverride.fromText("mace = 65 x breeze_rod"));
        assertNull(RepairOverride.fromText("mace = 2 x Breeze Rod"));
    }
}
