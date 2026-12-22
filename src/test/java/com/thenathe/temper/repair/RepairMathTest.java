package com.thenathe.temper.repair;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;

class RepairMathTest {
    @Test
    void eachUnitIsAnEqualShare() {
        assertEquals(2031, RepairMath.perUnit(2031, 1));
        assertEquals(204, RepairMath.perUnit(407, 2));
        assertEquals(198, RepairMath.perUnit(592, 3));
    }

    @Test
    void theStatedUnitsAlwaysMakeAFullRepair() {
        for (int durability = 1; durability < 3000; durability++) {
            for (int units = 1; units <= 9; units++) {
                int perUnit = RepairMath.perUnit(durability, units);
                assertEquals(true, perUnit * units >= durability);
                assertEquals(true, RepairMath.unitsFor(durability, durability, units) <= units);
            }
        }
    }

    @Test
    void lightDamageNeedsFewerUnits() {
        assertEquals(0, RepairMath.unitsFor(0, 592, 3));
        assertEquals(1, RepairMath.unitsFor(198, 592, 3));
        assertEquals(2, RepairMath.unitsFor(199, 592, 3));
    }

    @Test
    void overridesSurviveBeingWrittenAndRead() {
        List<RepairOverride> rules = List.of(new RepairOverride("minecraft:mace", "#minecraft:planks", 4));
        assertEquals(rules, RepairOverride.readList(RepairOverride.writeList(rules)));
    }

    @Test
    void badOverridesAreRefused() {
        assertThrows(JsonParseException.class, () -> RepairOverride.readList(JsonParser.parseString("{}")));
        assertThrows(JsonParseException.class, () -> RepairOverride.readList(JsonParser.parseString("[{\"item\":\"minecraft:mace\"}]")));
        assertThrows(JsonParseException.class,
                () -> RepairOverride.readList(JsonParser.parseString("[{\"item\":\"a:b\",\"material\":\"a:c\",\"units\":0}]")));
    }
}
