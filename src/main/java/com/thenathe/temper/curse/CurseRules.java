package com.thenathe.temper.curse;

import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** Which curses an item can still get. Kept apart from the game's registries so that it can be tested without them. */
final class CurseRules {
    private CurseRules() {
    }

    /**
     * @param present every enchantment on the item, cursed or not
     * @param fits whether a curse goes on this kind of item and is switched on
     * @param excludes whether two enchantments can't share an item
     */
    static <T> List<T> possible(List<T> curses, Set<T> present, Predicate<T> fits, BiPredicate<T, T> excludes) {
        return curses.stream()
                .filter(curse -> !present.contains(curse) && fits.test(curse))
                .filter(curse -> present.stream().noneMatch(other -> excludes.test(curse, other)))
                .toList();
    }
}
