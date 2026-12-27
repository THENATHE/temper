package com.thenathe.temper.pinnacle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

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

    /** Levels by enchantment, for those that are active and those at rest because an active one excludes them. */
    public record Levels<T>(Map<T, Integer> active, Map<T, Integer> resting) {
        public Levels(Map<T, Integer> active) {
            this(active, Map.of());
        }

        private int of(T enchantment) {
            return active.getOrDefault(enchantment, resting.getOrDefault(enchantment, 0));
        }

        private List<T> both() {
            return Stream.concat(active.keySet().stream(), resting.keySet().stream()).toList();
        }
    }

    /** What the rules need to know about an enchantment. */
    public interface Traits<T> {
        int maxLevel(T enchantment);

        boolean isCurse(T enchantment);

        /** Neither needed nor raised. */
        boolean isExcluded(T enchantment);

        /** Never needed, but can be raised on any kind of item if it is there. */
        boolean isOptional(T enchantment);

        /** True for one whose maximum is I and that still does more at II. */
        boolean isWorthRaisingFromOne(T enchantment);

        /** False for one that must be there but can't usefully go higher. */
        boolean isWorthRaising(T enchantment);

        boolean areCompatible(T first, T second);

        /** Whether the player switched it off. It is judged as if it were on, but never picked. */
        default boolean isSwitchedOff(T enchantment) {
            return false;
        }

        Purpose purpose(T enchantment);
    }

    private PinnacleRules() {
    }

    /**
     * Only active enchantments have to be at their maximum.
     *
     * @param levels what the item has
     * @param applicable everything the item could have
     * @param allowed how many places for raised enchantments it has, see {@link #upgrade}
     */
    public static <T> Verdict<T> judge(Kind kind, Levels<T> levels, Collection<T> applicable, int allowed, Traits<T> traits) {
        Verdict<T> unfinished = findUnfinished(kind, levels.active(), applicable, traits);
        if (unfinished != null) {
            return unfinished;
        }
        return new Verdict<>(steps(kind, levels, allowed, traits).isEmpty() ? Problem.NOTHING_TO_RAISE : Problem.NONE, List.of());
    }

    /**
     * Whether a finished item has at least one raised enchantment and no upgrade could raise another without putting one
     * back. Those at rest count as if they were at their maximum, since they can still get there.
     */
    public static <T> boolean isComplete(Kind kind, Levels<T> levels, Collection<T> applicable, int allowed, Traits<T> traits) {
        if (raised(levels, traits).isEmpty() || findUnfinished(kind, levels.active(), applicable, traits) != null) {
            return false;
        }
        Map<T, Integer> resting = new LinkedHashMap<>(levels.resting());
        resting.replaceAll((enchantment, level) -> Math.max(level, traits.maxLevel(enchantment)));
        return steps(kind, new Levels<>(levels.active(), resting), allowed, traits).stream().noneMatch(step -> step.putBack().isEmpty());
    }

    /** What an item still lacks, whether or not anything on it can go up; null if it lacks nothing. */
    private static <T> @Nullable Verdict<T> findUnfinished(Kind kind, Map<T, Integer> levels, Collection<T> applicable, Traits<T> traits) {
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
                .filter(enchantment -> !levels.containsKey(enchantment) && !traits.isCurse(enchantment))
                .filter(enchantment -> !traits.isExcluded(enchantment) && !traits.isOptional(enchantment))
                .filter(enchantment -> isNeeded(kind, enchantment, levels, traits))
                .filter(enchantment -> levels.keySet().stream().allMatch(present -> traits.areCompatible(enchantment, present)))
                .toList();
        return missing.isEmpty() ? null : new Verdict<>(Problem.MISSING, missing);
    }

    /**
     * Everything at its maximum, plus whatever the item still needs to be finished. Of enchantments that exclude each
     * other the first in {@code order} is added. An axe with neither purpose becomes a utility axe.
     */
    public static <T> Map<T, Integer> finish(Kind kind, Map<T, Integer> levels, Collection<T> applicable, Comparator<T> order, Traits<T> traits) {
        Map<T, Integer> result = new LinkedHashMap<>();
        levels.forEach((enchantment, level) -> result.put(enchantment, Math.max(level, traits.maxLevel(enchantment))));
        while (true) {
            Map<T, Integer> withoutCurses = new LinkedHashMap<>(result);
            withoutCurses.keySet().removeIf(traits::isCurse);
            Verdict<T> verdict = findUnfinished(kind, withoutCurses, applicable, traits);
            Optional<T> next = verdict == null ? Optional.empty() : wanted(verdict, applicable, traits).stream()
                    .filter(enchantment -> !result.containsKey(enchantment) && !traits.isCurse(enchantment) && !traits.isExcluded(enchantment))
                    .filter(enchantment -> result.keySet().stream().allMatch(present -> traits.areCompatible(enchantment, present)))
                    .min(order);
            if (next.isEmpty()) {
                return result;
            }
            result.put(next.get(), traits.maxLevel(next.get()));
        }
    }

    private static <T> Collection<T> wanted(Verdict<T> verdict, Collection<T> applicable, Traits<T> traits) {
        return switch (verdict.problem()) {
            case MISSING -> verdict.about();
            case NEEDS_COMBAT -> applicable.stream().filter(enchantment -> traits.purpose(enchantment) == Purpose.COMBAT).toList();
            case NEEDS_COMBAT_OR_UTILITY -> applicable.stream().filter(enchantment -> traits.purpose(enchantment) == Purpose.UTILITY).toList();
            default -> List.of();
        };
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
        if (traits.isSwitchedOff(enchantment)) {
            return false;
        }
        Purpose purpose = traits.purpose(enchantment);
        boolean suitsKind = switch (kind) {
            case ORDINARY -> true;
            case AXE -> purpose == Purpose.COMBAT || purpose == Purpose.UTILITY;
            case TRIDENT -> purpose == Purpose.COMBAT || purpose == Purpose.THROWING;
        };
        return (suitsKind || traits.isOptional(enchantment))
                && (traits.maxLevel(enchantment) > 1 || traits.isWorthRaisingFromOne(enchantment))
                && !traits.isCurse(enchantment) && !traits.isExcluded(enchantment) && traits.isWorthRaising(enchantment);
    }

    /** One way an upgrade can go: what goes back to its maximum first, and what may then be raised. */
    private record Step<T>(List<T> putBack, List<T> candidates) {
    }

    /**
     * The levels after an upgrade, which raises one enchantment that isn't raised yet.
     *
     * <p>Enchantments that exclude each other share one of the places for raised enchantments, however many of them
     * are raised. While a place is free, a random active enchantment goes up, as if there were none at rest. After that
     * the groups that have a place are completed, active or at rest, which takes no further places. Once that is done
     * too, a random group gives up its place, with everything in it back at its maximum, for an active enchantment
     * outside it.
     *
     * @param allowed how many places there are, or 0 for no limit
     * @param random gives a number from 0 up to, but not including, its argument
     */
    public static <T> Levels<T> upgrade(Kind kind, Levels<T> levels, int allowed, Traits<T> traits, IntUnaryOperator random) {
        List<Step<T>> steps = steps(kind, levels, allowed, traits);
        if (steps.isEmpty()) {
            return levels;
        }
        Step<T> step = steps.get(random.applyAsInt(steps.size()));
        T picked = step.candidates().get(random.applyAsInt(step.candidates().size()));
        Map<T, Integer> changes = new LinkedHashMap<>();
        step.putBack().forEach(enchantment -> changes.put(enchantment, traits.maxLevel(enchantment)));
        changes.put(picked, traits.maxLevel(picked) + 1);
        return new Levels<>(changed(levels.active(), changes), changed(levels.resting(), changes));
    }

    private static <T> Map<T, Integer> changed(Map<T, Integer> levels, Map<T, Integer> changes) {
        Map<T, Integer> result = new LinkedHashMap<>(levels);
        result.replaceAll(changes::getOrDefault);
        return result;
    }

    private static <T> List<Step<T>> steps(Kind kind, Levels<T> levels, int allowed, Traits<T> traits) {
        List<T> ready = levels.both().stream()
                .filter(enchantment -> levels.of(enchantment) == traits.maxLevel(enchantment) && canPick(kind, enchantment, traits))
                .toList();
        List<T> active = ready.stream().filter(levels.active()::containsKey).toList();
        List<T> raised = raised(levels, traits);
        List<Set<T>> places = groups(levels, traits).stream().filter(group -> raised.stream().anyMatch(group::contains)).toList();
        // Without another active enchantment to raise, a free place is of no use.
        if (!active.isEmpty() && (allowed <= 0 || places.size() < allowed)) {
            return List.of(new Step<>(List.of(), active));
        }
        List<T> sharingAPlace = ready.stream().filter(enchantment -> places.stream().anyMatch(group -> group.contains(enchantment))).toList();
        if (!sharingAPlace.isEmpty()) {
            return List.of(new Step<>(List.of(), sharingAPlace));
        }
        if (active.isEmpty()) {
            return List.of();
        }
        return places.stream().map(group -> new Step<>(raised.stream().filter(group::contains).toList(), active)).toList();
    }

    /** What is on the item, sorted into groups that exclude each other, directly or through others in the group. */
    private static <T> List<Set<T>> groups(Levels<T> levels, Traits<T> traits) {
        List<Set<T>> groups = new ArrayList<>();
        for (T enchantment : levels.both()) {
            Set<T> group = new LinkedHashSet<>(Set.of(enchantment));
            for (Set<T> other : List.copyOf(groups)) {
                if (other.stream().anyMatch(member -> !traits.areCompatible(enchantment, member))) {
                    group.addAll(other);
                    groups.remove(other);
                }
            }
            groups.add(group);
        }
        return groups;
    }

    /** Active enchantments that aren't raised yet but could be, whatever their level. */
    public static <T> List<T> raisable(Kind kind, Map<T, Integer> active, Traits<T> traits) {
        return active.keySet().stream()
                .filter(enchantment -> active.get(enchantment) <= traits.maxLevel(enchantment) && canPick(kind, enchantment, traits))
                .toList();
    }

    /** Everything above its maximum, active or at rest. */
    public static <T> List<T> raised(Levels<T> levels, Traits<T> traits) {
        return levels.both().stream().filter(enchantment -> levels.of(enchantment) > traits.maxLevel(enchantment)).toList();
    }
}
