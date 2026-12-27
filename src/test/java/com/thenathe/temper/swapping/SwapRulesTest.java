package com.thenathe.temper.swapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenathe.temper.swapping.SwapRules.Arrangement;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SwapRulesTest {
    private static final List<Set<String>> EXCLUSIVE = List.of(Set.of("fortune", "silk_touch"), Set.of("sharpness", "smite", "bane"),
            Set.of("riptide", "loyalty"), Set.of("riptide", "channeling"), Set.of("clumsiness", "grace"));

    private static final SwapRules.Traits<String> TRAITS = new SwapRules.Traits<>() {
        @Override
        public boolean areCompatible(String first, String second) {
            return EXCLUSIVE.stream().noneMatch(set -> set.contains(first) && set.contains(second));
        }

        @Override
        public boolean mayRest(String enchantment) {
            return !enchantment.equals("clumsiness");
        }

        @Override
        public boolean maySwitchOff(String enchantment) {
            return mayRest(enchantment) && !Set.of("sharpness", "smite").contains(enchantment);
        }

        @Override
        public boolean mayWake(String enchantment) {
            return !enchantment.equals("silk_touch_off");
        }
    };

    private static Optional<Arrangement<String>> activate(Map<String, Integer> active, Map<String, Integer> resting, String chosen) {
        return SwapRules.activate(new Arrangement<>(active, resting), chosen, TRAITS);
    }

    @Test
    void theChosenOneTakesTheOthersPlace() {
        assertEquals(new Arrangement<>(Map.of("silk_touch", 1, "efficiency", 4), Map.of("fortune", 3)),
                activate(Map.of("fortune", 3, "efficiency", 4), Map.of("silk_touch", 1), "silk_touch").orElseThrow());
        assertEquals(new Arrangement<>(Map.of("bane", 6), Map.of("smite", 2, "sharpness", 5)),
                activate(Map.of("sharpness", 5), Map.of("smite", 2, "bane", 6), "bane").orElseThrow());
    }

    @Test
    void oneCanTakeThePlaceOfSeveralAndBack() {
        Arrangement<String> diving = activate(Map.of("loyalty", 3, "channeling", 1), Map.of("riptide", 2), "riptide").orElseThrow();
        assertEquals(new Arrangement<>(Map.of("riptide", 2), Map.of("loyalty", 3, "channeling", 1)), diving);
        // Channeling only rested because of Riptide, so it comes back together with Loyalty.
        assertEquals(new Arrangement<>(Map.of("loyalty", 3, "channeling", 1), Map.of("riptide", 2)),
                SwapRules.activate(diving, "loyalty", TRAITS).orElseThrow());
    }

    @Test
    void whatIsNotAtRestOrMayNotChangeIsRefused() {
        assertTrue(activate(Map.of("fortune", 3), Map.of("silk_touch", 1), "looting").isEmpty());
        assertTrue(activate(Map.of("fortune", 3), Map.of("silk_touch", 1), "fortune").isEmpty());
        assertTrue(activate(Map.of("clumsiness", 1), Map.of("grace", 1), "grace").isEmpty());
        assertTrue(activate(Map.of(), Map.of("silk_touch_off", 1), "silk_touch_off").isEmpty());
    }

    @Test
    void onlyOneWakesWhenTheActiveOneLeaves() {
        Arrangement<String> after = SwapRules.wake(new Arrangement<>(Map.of("looting", 1), Map.of("smite", 2, "bane", 3)), TRAITS);
        assertEquals(2, after.active().size());
        assertEquals(1, after.resting().size());
    }

    private static Arrangement<String> withOff(Map<String, Integer> active, Map<String, Integer> resting, String... off) {
        return new Arrangement<>(active, resting, Set.of(off));
    }

    @Test
    void nothingWakesInPlaceOfWhatIsSwitchedOff() {
        Arrangement<String> on = new Arrangement<>(Map.of("fortune", 3, "efficiency", 4), Map.of("silk_touch", 1));
        Arrangement<String> off = withOff(Map.of("fortune", 3, "efficiency", 4), Map.of("silk_touch", 1), "fortune");
        assertEquals(off, SwapRules.switchOff(on, "fortune", TRAITS).orElseThrow());
        assertEquals(off, SwapRules.wake(off, TRAITS));
        assertEquals(on, SwapRules.activate(off, "fortune", TRAITS).orElseThrow());
    }

    @Test
    void theRivalOfWhatIsSwitchedOffTakesItsPlace() {
        Arrangement<String> off = withOff(Map.of("fortune", 3, "efficiency", 4), Map.of("silk_touch", 1), "fortune", "efficiency");
        assertEquals(withOff(Map.of("silk_touch", 1, "efficiency", 4), Map.of("fortune", 3), "efficiency"),
                SwapRules.activate(off, "silk_touch", TRAITS).orElseThrow());
    }

    @Test
    void whatIsNotOnOrHasToStayCannotBeSwitchedOff() {
        Arrangement<String> item = withOff(Map.of("clumsiness", 1, "looting", 2), Map.of("grace", 1), "looting");
        for (String enchantment : List.of("clumsiness", "looting", "grace", "sharpness")) {
            assertTrue(SwapRules.switchOff(item, enchantment, TRAITS).isEmpty(), enchantment);
        }
    }

    @Test
    void whatIsAlwaysOnOnlyMakesWayForARival() {
        Arrangement<String> on = new Arrangement<>(Map.of("sharpness", 5), Map.of("smite", 2));
        assertTrue(SwapRules.switchOff(on, "sharpness", TRAITS).isEmpty());
        assertEquals(new Arrangement<>(Map.of("smite", 2), Map.of("sharpness", 5)), SwapRules.activate(on, "smite", TRAITS).orElseThrow());
        // Version 0.5.0 let players switch it off.
        assertEquals(on, SwapRules.activate(withOff(Map.of("sharpness", 5), Map.of("smite", 2), "sharpness"), "sharpness", TRAITS).orElseThrow());
    }

    @Test
    void rivalsStandSideBySide() {
        assertEquals(List.of("sharpness", "smite", "bane", "fortune", "silk_touch", "looting", "unbreaking"),
                SwapRules.rivalsTogether(List.of("looting", "sharpness", "fortune", "smite", "unbreaking", "silk_touch", "bane"), TRAITS));
        assertEquals(List.of("looting", "smite", "unbreaking"), SwapRules.rivalsTogether(List.of("looting", "smite", "unbreaking"), TRAITS));
        assertEquals(List.of(), SwapRules.rivalsTogether(List.of(), TRAITS));
    }

    @Test
    void theOneThatOthersShareAsARivalStandsBetweenThem() {
        for (List<String> trident : List.of(List.of("riptide", "channeling", "impaling", "loyalty"), List.of("channeling", "impaling", "riptide", "loyalty"))) {
            assertEquals(List.of("channeling", "riptide", "loyalty", "impaling"), SwapRules.rivalsTogether(trident, TRAITS));
        }
    }
}
