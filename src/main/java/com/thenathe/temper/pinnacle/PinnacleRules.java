package com.thenathe.temper.pinnacle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/** Which enchanted items are finished enough for a pinnacle upgrade, and which enchantment one raises. */
public final class PinnacleRules {
    /** How an item is judged. Axes and tridents serve more than one purpose, so what is on them decides what they need. */
    public enum Kind {
        ORDINARY, AXE, TRIDENT
    }

    public enum Purpose {
        COMBAT,
        /** Efficiency, Fortune and Silk Touch, on axes. */
        UTILITY,
        /** What makes a trident fly, return or call lightning. */
        THROWING,
        /** Unbreaking, which every item needs. */
        DURABILITY,
        OTHER
    }

    public enum Problem {
        NONE,
        BELOW_MAXIMUM,
        CURSED,
        NEEDS_COMBAT,
        NEEDS_COMBAT_OR_UTILITY,
        MISSING,
        NOTHING_TO_RAISE
    }

    /** @param about the enchantments the problem is about; for {@code MISSING}, everything the item could still take */
    public record Verdict<T>(Problem problem, List<T> about) {
        public boolean isReady() {
            return problem == Problem.NONE;
        }
    }

    /** What the rules need to know about an enchantment. */
    public interface Traits<T> {
        int maxLevel(T enchantment);

        boolean isCurse(T enchantment);

        /** Neither needed nor raised. */
        boolean isExcluded(T enchantment);

        /** False for one that must be there but can't usefully go higher. */
        boolean isWorthRaising(T enchantment);

        boolean areCompatible(T first, T second);

        Purpose purpose(T enchantment);
    }

    private PinnacleRules() {
    }

    /**
     * @param levels what the item has
     * @param applicable everything the item could have
     */
    public static <T> Verdict<T> judge(Kind kind, Map<T, Integer> levels, Collection<T> applicable, Traits<T> traits) {
        List<T> below = levels.keySet().stream().filter(enchantment -> levels.get(enchantment) < traits.maxLevel(enchantment)).toList();
        if (!below.isEmpty()) {
            return new Verdict<>(Problem.BELOW_MAXIMUM, below);
        }
        List<T> curses = levels.keySet().stream().filter(traits::isCurse).toList();
        if (!curses.isEmpty()) {
            return new Verdict<>(Problem.CURSED, curses);
        }
        boolean hasCombat = has(Purpose.COMBAT, levels, traits);
        if (kind == Kind.TRIDENT && !hasCombat) {
            return new Verdict<>(Problem.NEEDS_COMBAT, List.of());
        }
        if (kind == Kind.AXE && !hasCombat && !has(Purpose.UTILITY, levels, traits)) {
            return new Verdict<>(Problem.NEEDS_COMBAT_OR_UTILITY, List.of());
        }
        List<T> missing = applicable.stream()
                .filter(enchantment -> !levels.containsKey(enchantment) && !traits.isCurse(enchantment) && !traits.isExcluded(enchantment))
                .filter(enchantment -> isNeeded(kind, enchantment, levels, traits))
                .filter(enchantment -> levels.keySet().stream().allMatch(present -> traits.areCompatible(enchantment, present)))
                .toList();
        if (!missing.isEmpty()) {
            return new Verdict<>(Problem.MISSING, missing);
        }
        boolean canRaise = levels.keySet().stream()
                .anyMatch(enchantment -> levels.get(enchantment) == traits.maxLevel(enchantment) && canPick(kind, enchantment, traits));
        return new Verdict<>(canRaise ? Problem.NONE : Problem.NOTHING_TO_RAISE, List.of());
    }

    private static <T> boolean has(Purpose purpose, Map<T, Integer> levels, Traits<T> traits) {
        return levels.keySet().stream().anyMatch(enchantment -> traits.purpose(enchantment) == purpose);
    }

    /**
     * An ordinary item needs all it can hold. An axe only needs the utility enchantments once it has one of them, and a
     * trident only those for throwing; which combat enchantments they have is up to the player.
     */
    private static <T> boolean isNeeded(Kind kind, T enchantment, Map<T, Integer> levels, Traits<T> traits) {
        Purpose purpose = traits.purpose(enchantment);
        return switch (kind) {
            case ORDINARY -> true;
            case AXE -> purpose == Purpose.DURABILITY || purpose == Purpose.UTILITY && has(Purpose.UTILITY, levels, traits);
            case TRIDENT -> purpose == Purpose.DURABILITY || purpose == Purpose.THROWING;
        };
    }

    private static <T> boolean canPick(Kind kind, T enchantment, Traits<T> traits) {
        Purpose purpose = traits.purpose(enchantment);
        boolean suitsKind = switch (kind) {
            case ORDINARY -> true;
            case AXE -> purpose == Purpose.COMBAT || purpose == Purpose.UTILITY;
            case TRIDENT -> purpose == Purpose.COMBAT || purpose == Purpose.THROWING;
        };
        return suitsKind && traits.maxLevel(enchantment) > 1 && !traits.isExcluded(enchantment) && traits.isWorthRaising(enchantment);
    }

    /**
     * The levels after an upgrade. An item that already has as many raised enchantments as it may gets one of them put
     * back first, and none that was raised before is picked again, so a repeated upgrade always changes something.
     *
     * @param random gives a number from 0 up to, but not including, its argument
     */
    public static <T> Map<T, Integer> upgrade(Kind kind, Map<T, Integer> levels, int allowed, Traits<T> traits, IntUnaryOperator random) {
        List<T> raised = new ArrayList<>(raised(levels, traits));
        List<T> candidates = levels.keySet().stream()
                .filter(enchantment -> levels.get(enchantment) == traits.maxLevel(enchantment) && canPick(kind, enchantment, traits))
                .toList();
        if (candidates.isEmpty()) {
            return levels;
        }
        Map<T, Integer> result = new LinkedHashMap<>(levels);
        while (raised.size() >= Math.max(1, allowed)) {
            T putBack = raised.remove(random.applyAsInt(raised.size()));
            result.put(putBack, traits.maxLevel(putBack));
        }
        T picked = candidates.get(random.applyAsInt(candidates.size()));
        result.put(picked, traits.maxLevel(picked) + 1);
        return result;
    }

    public static <T> List<T> raised(Map<T, Integer> levels, Traits<T> traits) {
        return levels.keySet().stream().filter(enchantment -> levels.get(enchantment) > traits.maxLevel(enchantment)).toList();
    }
}
