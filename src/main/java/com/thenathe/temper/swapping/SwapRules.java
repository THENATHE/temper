package com.thenathe.temper.swapping;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Which enchantments of an item are active and which rest. Of those that exclude each other only one is ever active. */
public final class SwapRules {
    /**
     * Levels by enchantment.
     *
     * @param active those that have their place on the item, whether or not the player switched them off
     * @param resting those that have to make way for an active one
     * @param off the active ones that are switched off. They do nothing but keep their place, so nothing they exclude
     *            starts to work without being chosen.
     */
    public record Arrangement<T>(Map<T, Integer> active, Map<T, Integer> resting, Set<T> off) {
        public Arrangement(Map<T, Integer> active, Map<T, Integer> resting) {
            this(active, resting, Set.of());
        }
    }

    /** What the rules need to know about enchantments. */
    public interface Traits<T> {
        boolean areCompatible(T first, T second);

        /** False for one that can't be put out of action, such as a curse. */
        boolean mayRest(T enchantment);

        /** False for one that only ever makes way for another. */
        boolean maySwitchOff(T enchantment);

        /** False for one that would do nothing if it were active, and so can't be chosen. */
        boolean mayWake(T enchantment);
    }

    private SwapRules() {
    }

    /**
     * Makes a resting enchantment active and rests what it excludes. Anything that was only resting because of those
     * wakes up with it. One that was switched off just goes on again. Empty if this isn't possible. No level ever changes.
     */
    public static <T> Optional<Arrangement<T>> activate(Arrangement<T> before, T chosen, Traits<T> traits) {
        Set<T> off = new LinkedHashSet<>(before.off());
        if (traits.mayWake(chosen) && off.remove(chosen)) {
            return Optional.of(new Arrangement<>(before.active(), before.resting(), off));
        }
        List<T> excluded = excludedBy(chosen, before.active(), traits);
        if (!before.resting().containsKey(chosen) || !traits.mayWake(chosen) || !excluded.stream().allMatch(traits::mayRest)) {
            return Optional.empty();
        }
        Map<T, Integer> active = new LinkedHashMap<>(before.active());
        Map<T, Integer> resting = new LinkedHashMap<>(before.resting());
        active.put(chosen, resting.remove(chosen));
        excluded.forEach(enchantment -> resting.put(enchantment, active.remove(enchantment)));
        excluded.forEach(off::remove);
        return Optional.of(wake(new Arrangement<>(active, resting, off), traits));
    }

    /** Switches an active enchantment off. Nothing wakes in its place. Empty if it isn't on or can't be switched off. */
    public static <T> Optional<Arrangement<T>> switchOff(Arrangement<T> before, T chosen, Traits<T> traits) {
        Set<T> off = new LinkedHashSet<>(before.off());
        if (!before.active().containsKey(chosen) || !traits.maySwitchOff(chosen) || !off.add(chosen)) {
            return Optional.empty();
        }
        return Optional.of(new Arrangement<>(before.active(), before.resting(), off));
    }

    /** Makes everything active that nothing active excludes any more, even if it does nothing for now. */
    public static <T> Arrangement<T> wake(Arrangement<T> before, Traits<T> traits) {
        Map<T, Integer> active = new LinkedHashMap<>(before.active());
        Map<T, Integer> resting = new LinkedHashMap<>(before.resting());
        for (T enchantment : before.resting().keySet()) {
            if (excludedBy(enchantment, active, traits).isEmpty()) {
                active.put(enchantment, resting.remove(enchantment));
            }
        }
        return new Arrangement<>(active, resting, before.off());
    }

    /**
     * The same enchantments with those that exclude each other side by side, one group after another, and then the rest.
     * Which of them are active makes no difference, so nothing moves when they are swapped.
     */
    public static <T> List<T> rivalsTogether(List<T> enchantments, Traits<T> traits) {
        Map<T, List<T>> rivals = new LinkedHashMap<>();
        for (T enchantment : enchantments) {
            rivals.put(enchantment, enchantments.stream()
                    .filter(other -> !other.equals(enchantment) && !traits.areCompatible(enchantment, other)).toList());
        }
        Set<T> ordered = new LinkedHashSet<>();
        for (T enchantment : enchantments) {
            if (!rivals.get(enchantment).isEmpty() && !ordered.contains(enchantment)) {
                ordered.addAll(groupOf(enchantment, rivals));
            }
        }
        ordered.addAll(enchantments);
        return List.copyOf(ordered);
    }

    /**
     * Everything linked to this one. Not all of a group need exclude each other, as with Channeling, Riptide and Loyalty.
     * Starting from the one with the fewest rivals puts the one they share in the middle.
     */
    private static <T> List<T> groupOf(T member, Map<T, List<T>> rivals) {
        Set<T> group = new LinkedHashSet<>(List.of(member));
        List<T> toVisit = new ArrayList<>(group);
        while (!toVisit.isEmpty()) {
            rivals.get(toVisit.removeFirst()).stream().filter(group::add).forEach(toVisit::add);
        }
        List<T> left = new ArrayList<>(rivals.keySet());
        left.retainAll(group);
        Comparator<T> fewestRivals = Comparator.comparingInt(enchantment -> rivals.get(enchantment).size());
        List<T> ordered = new ArrayList<>();
        while (!left.isEmpty()) {
            List<T> next = ordered.isEmpty() ? left : left.stream().filter(rivals.get(ordered.getLast())::contains).toList();
            T chosen = (next.isEmpty() ? left : next).stream().min(fewestRivals).orElseThrow();
            left.remove(chosen);
            ordered.add(chosen);
        }
        return ordered;
    }

    public static <T> List<T> excludedBy(T enchantment, Map<T, Integer> active, Traits<T> traits) {
        return active.keySet().stream().filter(other -> !other.equals(enchantment) && !traits.areCompatible(enchantment, other)).toList();
    }
}
