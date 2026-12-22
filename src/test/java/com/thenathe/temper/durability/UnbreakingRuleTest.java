package com.thenathe.temper.durability;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class UnbreakingRuleTest {
    @Test
    void eachLevelIgnoresAnotherQuarter() {
        assertEquals(List.of(0.0F, 0.25F, 0.5F, 0.75F, 1.0F), UnbreakingRule.chances(true));
    }

    @Test
    void theTopLevelCanBeMadeToWear() {
        assertEquals(List.of(0.0F, 0.25F, 0.5F, 0.75F, 0.8F), UnbreakingRule.chances(false));
        assertEquals(0.85F, UnbreakingRule.chanceToIgnore(6, false));
        assertEquals(1.0F, UnbreakingRule.chanceToIgnore(6, true));
    }
}
