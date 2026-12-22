package com.thenathe.temper.pinnacle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenathe.temper.pinnacle.PinnacleRules.Kind;
import com.thenathe.temper.pinnacle.PinnacleRules.Problem;
import com.thenathe.temper.pinnacle.PinnacleRules.Purpose;
import com.thenathe.temper.pinnacle.PinnacleRules.Verdict;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The rows of the requirement tables, with the game's own maximums and Temper's five levels of Unbreaking. */
class PinnacleRulesTest {
    private static final Map<String, Integer> MAXIMUM = Map.ofEntries(
            Map.entry("sharpness", 5), Map.entry("smite", 5), Map.entry("bane", 5), Map.entry("looting", 3),
            Map.entry("fire_aspect", 2), Map.entry("knockback", 2), Map.entry("sweeping_edge", 3), Map.entry("impaling", 5),
            Map.entry("efficiency", 5), Map.entry("fortune", 3), Map.entry("silk_touch", 1),
            Map.entry("loyalty", 3), Map.entry("riptide", 3), Map.entry("channeling", 1),
            Map.entry("protection", 4), Map.entry("fire_protection", 4), Map.entry("thorns", 3), Map.entry("respiration", 3),
            Map.entry("aqua_affinity", 1), Map.entry("swift_sneak", 3), Map.entry("feather_falling", 4), Map.entry("soul_speed", 3),
            Map.entry("depth_strider", 3), Map.entry("frost_walker", 2),
            Map.entry("unbreaking", 5), Map.entry("mending", 1), Map.entry("binding_curse", 1));

    private static final List<Set<String>> EXCLUSIVE = List.of(
            Set.of("sharpness", "smite", "bane", "impaling"), Set.of("fortune", "silk_touch"), Set.of("riptide", "loyalty"),
            Set.of("riptide", "channeling"), Set.of("protection", "fire_protection"), Set.of("depth_strider", "frost_walker"));

    private static final List<String> SWORD = List.of("sharpness", "smite", "bane", "looting", "fire_aspect", "knockback", "sweeping_edge",
            "unbreaking", "mending", "binding_curse");
    private static final List<String> AXE = List.of("sharpness", "smite", "bane", "efficiency", "fortune", "silk_touch", "unbreaking", "mending");
    private static final List<String> TRIDENT = List.of("impaling", "loyalty", "riptide", "channeling", "unbreaking", "mending");
    private static final List<String> ARMOR = List.of("protection", "fire_protection", "thorns", "unbreaking", "mending", "binding_curse");

    private static final PinnacleRules.Traits<String> TRAITS = new PinnacleRules.Traits<>() {
        @Override
        public int maxLevel(String enchantment) {
            return MAXIMUM.get(enchantment);
        }

        @Override
        public boolean isCurse(String enchantment) {
            return enchantment.endsWith("_curse");
        }

        @Override
        public boolean isExcluded(String enchantment) {
            return Set.of("mending", "thorns", "fire_aspect", "punch", "knockback").contains(enchantment);
        }

        @Override
        public boolean isWorthRaising(String enchantment) {
            return !enchantment.equals("unbreaking");
        }

        @Override
        public boolean areCompatible(String first, String second) {
            return EXCLUSIVE.stream().noneMatch(set -> set.contains(first) && set.contains(second));
        }

        @Override
        public Purpose purpose(String enchantment) {
            return switch (enchantment) {
                case "sharpness", "smite", "bane", "looting", "fire_aspect", "knockback", "impaling" -> Purpose.COMBAT;
                case "efficiency", "fortune", "silk_touch" -> Purpose.UTILITY;
                case "loyalty", "riptide", "channeling" -> Purpose.THROWING;
                case "unbreaking" -> Purpose.DURABILITY;
                default -> Purpose.OTHER;
            };
        }
    };

    private static Map<String, Integer> atMaximum(String... enchantments) {
        Map<String, Integer> levels = new LinkedHashMap<>();
        for (String enchantment : enchantments) {
            levels.put(enchantment, MAXIMUM.get(enchantment));
        }
        return levels;
    }

    private static Verdict<String> judge(Kind kind, List<String> applicable, String... enchantments) {
        return PinnacleRules.judge(kind, atMaximum(enchantments), applicable, TRAITS);
    }

    private static void assertReady(Kind kind, List<String> applicable, String... enchantments) {
        assertEquals(new Verdict<>(Problem.NONE, List.of()), judge(kind, applicable, enchantments));
    }

    private static void assertMissing(Verdict<String> verdict, String... missing) {
        assertEquals(Problem.MISSING, verdict.problem());
        assertEquals(Set.of(missing), Set.copyOf(verdict.about()));
    }

    /** Everything an upgrade can turn out to raise on this item. */
    private static Set<String> possiblePicks(Kind kind, String... enchantments) {
        Map<String, Integer> levels = atMaximum(enchantments);
        Random random = new Random(1);
        Set<String> picks = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            picks.addAll(PinnacleRules.raised(PinnacleRules.upgrade(kind, levels, 1, TRAITS, random::nextInt), TRAITS));
        }
        return picks;
    }

    @Test
    void swordNeedsEverythingItCanHold() {
        assertReady(Kind.ORDINARY, SWORD, "sharpness", "looting", "sweeping_edge", "unbreaking");
        assertReady(Kind.ORDINARY, SWORD, "smite", "looting", "sweeping_edge", "unbreaking", "mending");
        assertMissing(judge(Kind.ORDINARY, SWORD, "sharpness", "looting", "unbreaking"), "sweeping_edge");
        assertMissing(judge(Kind.ORDINARY, SWORD, "looting", "sweeping_edge", "unbreaking"), "sharpness", "smite", "bane");
    }

    @Test
    void anythingBelowItsMaximumHoldsTheItemBackEvenIfExcluded() {
        Map<String, Integer> levels = atMaximum("sharpness", "looting", "sweeping_edge", "unbreaking");
        levels.put("knockback", 1);
        assertEquals(new Verdict<>(Problem.BELOW_MAXIMUM, List.of("knockback")), PinnacleRules.judge(Kind.ORDINARY, levels, SWORD, TRAITS));
        assertEquals(Problem.CURSED, judge(Kind.ORDINARY, SWORD, "sharpness", "looting", "sweeping_edge", "unbreaking", "binding_curse").problem());
    }

    @Test
    void combatAxeNeedsOneCombatStatOfAnyKind() {
        assertReady(Kind.AXE, AXE, "sharpness", "unbreaking");
        assertReady(Kind.AXE, AXE, "looting", "unbreaking");
        assertMissing(judge(Kind.AXE, AXE, "sharpness"), "unbreaking");
        assertEquals(Set.of("sharpness", "looting"), possiblePicks(Kind.AXE, "sharpness", "looting", "fire_aspect", "unbreaking"));
    }

    @Test
    void utilityAxeNeedsEfficiencyAndOneOfFortuneAndSilkTouch() {
        assertReady(Kind.AXE, AXE, "efficiency", "fortune", "unbreaking");
        assertReady(Kind.AXE, AXE, "efficiency", "silk_touch", "unbreaking");
        assertMissing(judge(Kind.AXE, AXE, "efficiency", "unbreaking"), "fortune", "silk_touch");
        assertMissing(judge(Kind.AXE, AXE, "fortune", "unbreaking"), "efficiency");
        assertEquals(Set.of("efficiency", "fortune"), possiblePicks(Kind.AXE, "efficiency", "fortune", "unbreaking"));
        assertEquals(Set.of("efficiency"), possiblePicks(Kind.AXE, "efficiency", "silk_touch", "unbreaking"));
    }

    @Test
    void comboAxeNeedsBothAndMayRaiseEither() {
        assertReady(Kind.AXE, AXE, "sharpness", "efficiency", "fortune", "unbreaking");
        assertReady(Kind.AXE, AXE, "bane", "efficiency", "silk_touch", "unbreaking");
        assertMissing(judge(Kind.AXE, AXE, "sharpness", "efficiency", "unbreaking"), "fortune", "silk_touch");
        assertMissing(judge(Kind.AXE, AXE, "sharpness", "silk_touch", "unbreaking"), "efficiency");
        assertEquals(Set.of("sharpness", "looting", "efficiency", "fortune"),
                possiblePicks(Kind.AXE, "sharpness", "looting", "efficiency", "fortune", "unbreaking"));
    }

    @Test
    void anAxeWithNeitherCannotBeUpgraded() {
        assertEquals(Problem.NEEDS_COMBAT_OR_UTILITY, judge(Kind.AXE, AXE, "unbreaking", "mending").problem());
    }

    @Test
    void extraCombatStatsOnAnAxeMustBeAtMaximumToo() {
        Map<String, Integer> levels = atMaximum("sharpness", "unbreaking");
        levels.put("looting", 2);
        assertEquals(new Verdict<>(Problem.BELOW_MAXIMUM, List.of("looting")), PinnacleRules.judge(Kind.AXE, levels, AXE, TRAITS));
    }

    @Test
    void tridentNeedsACombatStatAndAWayToFly() {
        assertReady(Kind.TRIDENT, TRIDENT, "impaling", "riptide", "unbreaking");
        assertReady(Kind.TRIDENT, TRIDENT, "bane", "loyalty", "channeling", "unbreaking");
        assertReady(Kind.TRIDENT, TRIDENT, "looting", "riptide", "unbreaking");
        assertEquals(Problem.NEEDS_COMBAT, judge(Kind.TRIDENT, TRIDENT, "riptide", "unbreaking").problem());
        assertMissing(judge(Kind.TRIDENT, TRIDENT, "impaling", "loyalty", "unbreaking"), "channeling");
        assertMissing(judge(Kind.TRIDENT, TRIDENT, "impaling", "channeling", "unbreaking"), "loyalty");
        assertEquals(Set.of("bane", "looting", "loyalty"), possiblePicks(Kind.TRIDENT, "bane", "looting", "loyalty", "channeling", "unbreaking"));
        assertEquals(Set.of("impaling", "riptide"), possiblePicks(Kind.TRIDENT, "impaling", "riptide", "unbreaking"));
    }

    @Test
    void armorNeedsWhatItsSlotCanHold() {
        List<String> helmet = with(ARMOR, "respiration", "aqua_affinity");
        assertReady(Kind.ORDINARY, helmet, "protection", "respiration", "aqua_affinity", "unbreaking");
        assertMissing(judge(Kind.ORDINARY, helmet, "protection", "respiration", "unbreaking"), "aqua_affinity");

        assertReady(Kind.ORDINARY, ARMOR, "protection", "unbreaking");
        assertReady(Kind.ORDINARY, ARMOR, "fire_protection", "unbreaking", "thorns", "mending");
        assertMissing(judge(Kind.ORDINARY, ARMOR, "protection"), "unbreaking");
        assertMissing(judge(Kind.ORDINARY, ARMOR, "unbreaking"), "protection", "fire_protection");
        assertEquals(Set.of("protection"), possiblePicks(Kind.ORDINARY, "protection", "thorns", "unbreaking"));

        List<String> leggings = with(ARMOR, "swift_sneak");
        assertReady(Kind.ORDINARY, leggings, "protection", "swift_sneak", "unbreaking");
        assertMissing(judge(Kind.ORDINARY, leggings, "protection", "unbreaking"), "swift_sneak");

        List<String> boots = with(ARMOR, "feather_falling", "soul_speed", "depth_strider", "frost_walker");
        assertReady(Kind.ORDINARY, boots, "protection", "feather_falling", "soul_speed", "frost_walker", "unbreaking");
        assertMissing(judge(Kind.ORDINARY, boots, "protection", "feather_falling", "soul_speed", "unbreaking"), "depth_strider", "frost_walker");
        assertEquals(Set.of("protection", "feather_falling", "soul_speed", "depth_strider"),
                possiblePicks(Kind.ORDINARY, "protection", "feather_falling", "soul_speed", "depth_strider", "unbreaking"));
    }

    private static List<String> with(List<String> base, String... more) {
        return Stream.concat(base.stream(), Stream.of(more)).toList();
    }

    @Test
    void unbreakingAloneCannotBeRaised() {
        assertEquals(Problem.NOTHING_TO_RAISE, judge(Kind.ORDINARY, List.of("unbreaking", "mending"), "unbreaking").problem());
    }

    @Test
    void anotherUpgradeMovesTheExtraLevelElsewhere() {
        Random random = new Random(7);
        Map<String, Integer> levels = atMaximum("sharpness", "looting", "sweeping_edge", "unbreaking");
        String before = "";
        for (int i = 0; i < 200; i++) {
            levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 1, TRAITS, random::nextInt);
            List<String> raised = PinnacleRules.raised(levels, TRAITS);
            assertEquals(1, raised.size());
            assertNotEquals(before, raised.getFirst());
            assertEquals(MAXIMUM.get(raised.getFirst()) + 1, levels.get(raised.getFirst()));
            before = raised.getFirst();
        }
    }

    @Test
    void aHigherLimitFillsUpBeforeAnythingIsReplaced() {
        Random random = new Random(3);
        Map<String, Integer> levels = atMaximum("sharpness", "looting", "sweeping_edge", "unbreaking");
        for (int upgrades = 1; upgrades <= 5; upgrades++) {
            levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 2, TRAITS, random::nextInt);
            assertEquals(Math.min(2, upgrades), PinnacleRules.raised(levels, TRAITS).size());
        }
    }

    @Test
    void anItemWhoseOnlyChoiceIsAlreadyRaisedIsRefused() {
        Map<String, Integer> levels = atMaximum("protection", "unbreaking");
        levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 1, TRAITS, bound -> 0);
        assertEquals(5, levels.get("protection"));
        assertEquals(Problem.NOTHING_TO_RAISE, PinnacleRules.judge(Kind.ORDINARY, levels, ARMOR, TRAITS).problem());
        assertTrue(PinnacleRules.raised(levels, TRAITS).contains("protection"));
    }
}
