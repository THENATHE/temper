package com.thenathe.temper.pinnacle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenathe.temper.pinnacle.PinnacleRules.Kind;
import com.thenathe.temper.pinnacle.PinnacleRules.Levels;
import com.thenathe.temper.pinnacle.PinnacleRules.Problem;
import com.thenathe.temper.pinnacle.PinnacleRules.Purpose;
import com.thenathe.temper.pinnacle.PinnacleRules.Verdict;
import java.util.Comparator;
import java.util.HashMap;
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

    private static final PinnacleRules.Traits<String> TRAITS = new Rules(false, false);

    /** Whether upgrades may raise Silk Touch and Mending, which both stop at I otherwise. */
    private record Rules(boolean raisesSilkTouch, boolean raisesMending) implements PinnacleRules.Traits<String> {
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
            return Set.of("mending", "thorns", "fire_aspect", "punch", "knockback").contains(enchantment) && !isOptional(enchantment);
        }

        @Override
        public boolean isOptional(String enchantment) {
            return raisesMending && enchantment.equals("mending");
        }

        @Override
        public boolean isWorthRaisingFromOne(String enchantment) {
            return isOptional(enchantment) || raisesSilkTouch && enchantment.equals("silk_touch");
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
    }

    private static Map<String, Integer> atMaximum(String... enchantments) {
        Map<String, Integer> levels = new LinkedHashMap<>();
        for (String enchantment : enchantments) {
            levels.put(enchantment, MAXIMUM.get(enchantment));
        }
        return levels;
    }

    private static Verdict<String> judge(Kind kind, List<String> applicable, String... enchantments) {
        return PinnacleRules.judge(kind, new Levels<>(atMaximum(enchantments)), applicable, 1, TRAITS);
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
        return possiblePicks(kind, TRAITS, enchantments);
    }

    private static Set<String> possiblePicks(Kind kind, PinnacleRules.Traits<String> traits, String... enchantments) {
        Levels<String> levels = new Levels<>(atMaximum(enchantments));
        Random random = new Random(1);
        Set<String> picks = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            picks.addAll(PinnacleRules.raised(PinnacleRules.upgrade(kind, levels, 1, traits, random::nextInt), traits));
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
        assertEquals(new Verdict<>(Problem.BELOW_MAXIMUM, List.of("knockback")), PinnacleRules.judge(Kind.ORDINARY, new Levels<>(levels), SWORD, 1, TRAITS));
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
        assertEquals(new Verdict<>(Problem.BELOW_MAXIMUM, List.of("looting")), PinnacleRules.judge(Kind.AXE, new Levels<>(levels), AXE, 1, TRAITS));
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

    private static List<String> raised(Levels<String> levels) {
        return PinnacleRules.raised(levels, TRAITS);
    }

    @Test
    void anotherUpgradeMovesTheExtraLevelElsewhere() {
        Random random = new Random(7);
        Levels<String> levels = new Levels<>(atMaximum("sharpness", "looting", "sweeping_edge", "unbreaking"));
        String before = "";
        for (int i = 0; i < 200; i++) {
            levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 1, TRAITS, random::nextInt);
            List<String> raised = raised(levels);
            assertEquals(1, raised.size());
            assertNotEquals(before, raised.getFirst());
            assertEquals(MAXIMUM.get(raised.getFirst()) + 1, levels.active().get(raised.getFirst()));
            before = raised.getFirst();
        }
    }

    @Test
    void aHigherLimitFillsUpBeforeAnythingIsReplaced() {
        Random random = new Random(3);
        Levels<String> levels = new Levels<>(atMaximum("sharpness", "looting", "sweeping_edge", "unbreaking"));
        for (int upgrades = 1; upgrades <= 5; upgrades++) {
            levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 2, TRAITS, random::nextInt);
            assertEquals(Math.min(2, upgrades), raised(levels).size());
        }
    }

    @Test
    void withoutALimitEverythingGoesUpOnceAndNothingMoves() {
        Random random = new Random(5);
        Levels<String> levels = new Levels<>(atMaximum("sharpness", "looting", "sweeping_edge", "unbreaking"));
        for (int upgrades = 1; upgrades <= 3; upgrades++) {
            assertTrue(PinnacleRules.judge(Kind.ORDINARY, levels, SWORD, 0, TRAITS).isReady());
            List<String> before = raised(levels);
            levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 0, TRAITS, random::nextInt);
            assertEquals(upgrades, raised(levels).size());
            assertTrue(raised(levels).containsAll(before));
        }
        assertEquals(Problem.NOTHING_TO_RAISE, PinnacleRules.judge(Kind.ORDINARY, levels, SWORD, 0, TRAITS).problem());
        assertEquals(levels, PinnacleRules.upgrade(Kind.ORDINARY, levels, 0, TRAITS, random::nextInt));
    }

    @Test
    void anItemWhoseOnlyChoiceIsAlreadyRaisedIsRefused() {
        Levels<String> levels = new Levels<>(atMaximum("protection", "unbreaking"));
        levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 1, TRAITS, bound -> 0);
        assertEquals(5, levels.active().get("protection"));
        assertEquals(Problem.NOTHING_TO_RAISE, PinnacleRules.judge(Kind.ORDINARY, levels, ARMOR, 1, TRAITS).problem());
        assertEquals(List.of("protection"), raised(levels));
    }

    private static Levels<String> swordWithRest() {
        return new Levels<>(atMaximum("smite", "looting", "sweeping_edge", "unbreaking"), atMaximum("bane", "sharpness"));
    }

    @Test
    void whileThereIsRoomTheEnchantmentsAtRestChangeNothing() {
        Levels<String> plain = new Levels<>(swordWithRest().active());
        Map<String, Integer> firstPicks = new HashMap<>();
        for (int seed = 0; seed < 3000; seed++) {
            Random random = new Random(seed);
            Random sameRandom = new Random(seed);
            Levels<String> withRest = swordWithRest();
            Levels<String> without = plain;
            for (int upgrades = 1; upgrades <= 2; upgrades++) {
                withRest = PinnacleRules.upgrade(Kind.ORDINARY, withRest, 2, TRAITS, random::nextInt);
                without = PinnacleRules.upgrade(Kind.ORDINARY, without, 2, TRAITS, sameRandom::nextInt);
                assertEquals(without.active(), withRest.active());
                assertEquals(swordWithRest().resting(), withRest.resting());
                if (upgrades == 1) {
                    firstPicks.merge(raised(withRest).getFirst(), 1, Integer::sum);
                }
            }
        }
        assertEquals(Set.of("smite", "looting", "sweeping_edge"), firstPicks.keySet());
        firstPicks.values().forEach(count -> assertTrue(count > 850 && count < 1150, "picked " + count + " times in 3000"));
    }

    @Test
    void onceTheLimitIsReachedTheRestOfARaisedGroupFollows() {
        int withSmite = 0;
        for (int seed = 0; seed < 500; seed++) {
            Random random = new Random(seed);
            Levels<String> levels = swordWithRest();
            for (int i = 0; i < 2; i++) {
                levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 2, TRAITS, random::nextInt);
            }
            if (!raised(levels).contains("smite")) {
                continue;
            }
            withSmite++;
            Set<String> expected = new HashSet<>(raised(levels));
            expected.addAll(Set.of("bane", "sharpness"));
            for (int i = 0; i < 2; i++) {
                assertTrue(PinnacleRules.judge(Kind.ORDINARY, levels, SWORD, 2, TRAITS).isReady());
                levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 2, TRAITS, random::nextInt);
            }
            assertEquals(expected, Set.copyOf(raised(levels)));
            assertEquals(Map.of("bane", 6, "sharpness", 6), levels.resting());
        }
        assertTrue(withSmite > 100);
    }

    @Test
    void oneAtRestBelowItsMaximumIsPassedOver() {
        Map<String, Integer> resting = atMaximum("bane", "sharpness");
        resting.put("bane", 4);
        Levels<String> levels = new Levels<>(atMaximum("smite", "looting", "sweeping_edge", "unbreaking"), resting);
        levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 1, TRAITS, bound -> 0);
        levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 1, TRAITS, bound -> 0);
        assertEquals(List.of("smite", "sharpness"), raised(levels));
        levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 1, TRAITS, bound -> 0);
        assertEquals(List.of("looting"), raised(levels));
        assertEquals(4, levels.resting().get("bane"));
    }

    @Test
    void aWholeGroupSharesOnePlaceAndGivesItUpTogether() {
        Random random = new Random(11);
        Levels<String> levels = PinnacleRules.upgrade(Kind.ORDINARY, swordWithRest(), 1, TRAITS, bound -> 0);
        assertEquals(List.of("smite"), raised(levels));
        for (int i = 0; i < 2; i++) {
            levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 1, TRAITS, random::nextInt);
        }
        assertEquals(Set.of("smite", "bane", "sharpness"), Set.copyOf(raised(levels)));

        levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 1, TRAITS, random::nextInt);
        assertEquals(1, raised(levels).size());
        assertTrue(Set.of("looting", "sweeping_edge").contains(raised(levels).getFirst()));
        assertEquals(atMaximum("bane", "sharpness"), levels.resting());
        assertEquals(5, levels.active().get("smite"));
    }

    @Test
    void fortuneAndSilkTouchBothGoUpWhereSilkTouchCan() {
        Rules rules = new Rules(true, false);
        Levels<String> levels = new Levels<>(atMaximum("fortune", "efficiency", "unbreaking"), atMaximum("silk_touch"));
        for (int i = 0; i < 2; i++) {
            levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 1, rules, bound -> 0);
        }
        assertEquals(List.of("fortune", "silk_touch"), PinnacleRules.raised(levels, rules));
        assertEquals(2, levels.resting().get("silk_touch"));
    }

    @Test
    void oneAtRestIsRaisedBelowTheLimitOnlyIfNothingActiveIsLeft() {
        Levels<String> levels = new Levels<>(atMaximum("protection", "unbreaking"), atMaximum("fire_protection"));
        levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 3, TRAITS, bound -> 0);
        assertEquals(List.of("protection"), raised(levels));
        levels = PinnacleRules.upgrade(Kind.ORDINARY, levels, 3, TRAITS, bound -> 0);
        assertEquals(List.of("protection", "fire_protection"), raised(levels));
        assertEquals(Problem.NOTHING_TO_RAISE, PinnacleRules.judge(Kind.ORDINARY, levels, ARMOR, 3, TRAITS).problem());
    }

    private static boolean isComplete(Levels<String> levels, int allowed) {
        return PinnacleRules.isComplete(Kind.ORDINARY, levels, SWORD, allowed, TRAITS);
    }

    private static Map<String, Integer> raisedTo(Map<String, Integer> levels, String... enchantments) {
        for (String enchantment : enchantments) {
            levels.put(enchantment, MAXIMUM.get(enchantment) + 1);
        }
        return levels;
    }

    @Test
    void anItemIsCompleteOnceEveryPlaceIsTaken() {
        String[] sword = {"sharpness", "looting", "sweeping_edge", "unbreaking"};
        assertFalse(isComplete(new Levels<>(atMaximum(sword)), 1));
        Levels<String> one = new Levels<>(raisedTo(atMaximum(sword), "sharpness"));
        assertTrue(isComplete(one, 1));
        assertFalse(isComplete(one, 2));
        Levels<String> two = new Levels<>(raisedTo(atMaximum(sword), "sharpness", "looting"));
        assertTrue(isComplete(two, 2));
        assertFalse(isComplete(two, 0));
        // Unbreaking can't go higher, so nothing is left even without a limit.
        Levels<String> all = new Levels<>(raisedTo(atMaximum(sword), "sharpness", "looting", "sweeping_edge"));
        assertTrue(isComplete(all, 0));
        assertTrue(isComplete(all, 64));
    }

    @Test
    void whatAnUpgradeNeverPicksDoesNotKeepAnItemFromBeingComplete() {
        Levels<String> levels = new Levels<>(raisedTo(atMaximum("sharpness", "looting", "sweeping_edge", "unbreaking", "mending", "knockback"),
                "sharpness", "looting", "sweeping_edge"));
        assertTrue(isComplete(levels, 0));
        assertFalse(PinnacleRules.isComplete(Kind.ORDINARY, levels, SWORD, 0, new Rules(false, true)));
    }

    @Test
    void anUnfinishedOrCursedItemIsNotComplete() {
        assertFalse(isComplete(new Levels<>(raisedTo(atMaximum("sharpness", "looting", "unbreaking"), "sharpness")), 1));
        Map<String, Integer> below = raisedTo(atMaximum("sharpness", "looting", "sweeping_edge", "unbreaking"), "sharpness");
        below.put("looting", 2);
        assertFalse(isComplete(new Levels<>(below), 1));
        assertFalse(isComplete(new Levels<>(raisedTo(atMaximum("sharpness", "looting", "sweeping_edge", "unbreaking", "binding_curse"),
                "sharpness")), 1));
    }

    @Test
    void aGroupThatSharesAPlaceHasToBeRaisedAsAWhole() {
        Map<String, Integer> active = raisedTo(atMaximum("smite", "looting", "sweeping_edge", "unbreaking"), "smite");
        assertFalse(isComplete(new Levels<>(active, atMaximum("sharpness")), 1));
        assertFalse(isComplete(new Levels<>(active, Map.of("sharpness", 2)), 1));
        assertTrue(isComplete(new Levels<>(active, raisedTo(atMaximum("sharpness"), "sharpness")), 1));
        // Smite and Sharpness have no place of their own while Looting has the only one.
        Map<String, Integer> elsewhere = raisedTo(atMaximum("smite", "looting", "sweeping_edge", "unbreaking"), "looting");
        assertTrue(isComplete(new Levels<>(elsewhere, atMaximum("sharpness")), 1));
    }

    @Test
    void silkTouchCanOnlyBePickedWithItsSetting() {
        assertEquals(Set.of("efficiency"), possiblePicks(Kind.ORDINARY, "efficiency", "silk_touch", "unbreaking"));
        assertEquals(Set.of("efficiency", "silk_touch"),
                possiblePicks(Kind.ORDINARY, new Rules(true, false), "efficiency", "silk_touch", "unbreaking"));
    }

    @Test
    void mendingCanBePickedInSomeModesButIsNeverNeeded() {
        Rules rules = new Rules(false, true);
        assertEquals(Set.of("protection", "mending"), possiblePicks(Kind.ORDINARY, rules, "protection", "mending", "unbreaking"));
        assertEquals(Set.of("sharpness", "mending"), possiblePicks(Kind.AXE, rules, "sharpness", "mending", "unbreaking"));
        assertTrue(PinnacleRules.judge(Kind.ORDINARY, new Levels<>(atMaximum("protection", "unbreaking")), ARMOR, 1, rules).isReady());
    }

    private static Map<String, Integer> finished(Kind kind, List<String> applicable, Map<String, Integer> levels) {
        return PinnacleRules.finish(kind, levels, applicable, Comparator.naturalOrder(), TRAITS);
    }

    @Test
    void finishingAddsWhatIsNeededAndNoMore() {
        assertEquals(atMaximum("bane", "looting", "sweeping_edge", "unbreaking"), finished(Kind.ORDINARY, SWORD, Map.of()));
        assertEquals(atMaximum("smite", "knockback", "looting", "sweeping_edge", "unbreaking"),
                finished(Kind.ORDINARY, SWORD, Map.of("smite", 2, "knockback", 1)));
        assertEquals(atMaximum("efficiency", "fortune", "unbreaking"), finished(Kind.AXE, AXE, Map.of()));
        assertEquals(atMaximum("sharpness", "unbreaking"), finished(Kind.AXE, AXE, Map.of("sharpness", 1)));
        assertEquals(atMaximum("impaling", "riptide", "unbreaking"), finished(Kind.TRIDENT, TRIDENT, Map.of("riptide", 1)));
        assertEquals(6, finished(Kind.ORDINARY, SWORD, Map.of("sharpness", 6)).get("sharpness"));
    }

    @Test
    void theCommandPicksFromWhateverIsActiveAndNotRaised() {
        Map<String, Integer> levels = atMaximum("sharpness", "looting", "unbreaking", "mending", "fire_aspect");
        levels.put("looting", 1);
        levels.put("sharpness", 6);
        assertEquals(List.of("looting"), PinnacleRules.raisable(Kind.ORDINARY, levels, TRAITS));
    }
}
