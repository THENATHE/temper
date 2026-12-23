package com.thenathe.temper.leveling;

import java.util.function.IntUnaryOperator;

/** The arithmetic of earning levels, without any game objects. */
public final class Leveling {
    /** Items with less than this much durability level at the basic rate. */
    private static final int DURABILITY_PER_FACTOR = 100;

    /** @param points progress towards the level after {@code level}; always 0 at the maximum */
    public record Standing(int level, int points) {
    }

    private Leveling() {
    }

    /** How many times over an item with this much durability must earn each level. */
    public static int itemFactor(int maxDurability) {
        return Math.max(1, maxDurability / DURABILITY_PER_FACTOR);
    }

    /** Points needed for one level, given the enchantment's own cost of the level to be reached. */
    public static int pointsNeeded(int itemFactor, int costOfNextLevel) {
        return Math.max(1, itemFactor) * Math.max(1, costOfNextLevel);
    }

    /** The points left to earn for something that levels {@code speed} times as fast. */
    public static int sped(int points, int speed) {
        return Math.ceilDiv(points, Math.max(1, speed));
    }

    /**
     * Turns points into as many levels as they pay for, carrying the rest over. An enchantment at or above its
     * maximum keeps its level and holds no points.
     *
     * @param neededFor the points that reaching a given level costs
     */
    public static Standing settle(int level, long points, int maxLevel, IntUnaryOperator neededFor) {
        while (level < maxLevel) {
            int needed = neededFor.applyAsInt(level + 1);
            if (points < needed) {
                return new Standing(level, (int) points);
            }
            points -= needed;
            level++;
        }
        return new Standing(level, 0);
    }

    /**
     * Combines one enchantment found on both items in an anvil: equal levels add their points together, otherwise
     * the higher level wins along with its own points. A level of 0 means the item doesn't have the enchantment.
     */
    public static Standing combine(Standing first, Standing second) {
        if (first.level() == second.level()) {
            return new Standing(first.level(), (int) Math.min(Integer.MAX_VALUE, (long) first.points() + second.points()));
        }
        return first.level() > second.level() ? first : second;
    }
}
