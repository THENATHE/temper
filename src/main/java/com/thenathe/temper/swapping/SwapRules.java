package com.thenathe.temper.swapping;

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

    /** Switches an active enchantment off. Nothing wakes in its place. Empty if it isn't on or has to stay on. */
    public static <T> Optional<Arrangement<T>> switchOff(Arrangement<T> before, T chosen, Traits<T> traits) {
        Set<T> off = new LinkedHashSet<>(before.off());
        if (!before.active().containsKey(chosen) || !traits.mayRest(chosen) || !off.add(chosen)) {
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

    public static <T> List<T> excludedBy(T enchantment, Map<T, Integer> active, Traits<T> traits) {
        return active.keySet().stream().filter(other -> !other.equals(enchantment) && !traits.areCompatible(enchantment, other)).toList();
    }
}
