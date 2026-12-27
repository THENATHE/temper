package com.thenathe.temper.curse;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import org.junit.jupiter.api.Test;

class CurseRulesTest {
    private static final List<String> CURSES = List.of("binding", "vanishing", "brittle", "weight", "refusal");
    private static final BiPredicate<String, String> EXCLUDES = (first, second) -> !first.equals(second) && List.of("brittle", "refusal").containsAll(List.of(first, second));

    private static List<String> possible(Set<String> present, String... unfit) {
        return CurseRules.possible(CURSES, present, curse -> !List.of(unfit).contains(curse), EXCLUDES);
    }

    @Test
    void anUntouchedItemCanGetEveryCurseThatFits() {
        assertEquals(CURSES, possible(Set.of()));
        assertEquals(List.of("vanishing", "brittle", "refusal"), possible(Set.of("sharpness"), "binding", "weight"));
    }

    @Test
    void noCurseComesTwice() {
        assertEquals(List.of("binding", "brittle", "refusal"), possible(Set.of("vanishing", "weight")));
    }

    @Test
    void whatExcludesACurseKeepsItAway() {
        assertEquals(List.of("binding", "vanishing", "weight"), possible(Set.of("brittle")));
        assertEquals(List.of("binding", "vanishing", "weight"), possible(Set.of("refusal")));
    }
}
