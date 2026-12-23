package com.thenathe.temper.repair;

import net.minecraft.world.entity.player.Player;

/** Counts a player's experience in points. */
final class Experience {
    private Experience() {
    }

    /** What the player's levels and bar are worth. The game's own total also counts what has been spent on levels. */
    static int of(Player player) {
        double points = forLevels(player.experienceLevel) + Math.floor(player.experienceProgress * player.getXpNeededForNextLevel() + 0.001);
        return (int) Math.clamp(points, 0, Integer.MAX_VALUE);
    }

    /** Points from nothing to {@code level}, which is the sum of what the game asks for each level. */
    static double forLevels(int level) {
        double levels = level;
        if (level <= 15) {
            return levels * levels + 6 * levels;
        }
        if (level <= 30) {
            return 2.5 * levels * levels - 40.5 * levels + 360;
        }
        return 4.5 * levels * levels - 162.5 * levels + 2220;
    }

    /** The part of {@code offered} points that repairs took, when all of them would have restored {@code possible}. */
    static int spentOn(int repaired, int possible, int offered) {
        return possible <= 0 || repaired >= possible ? offered : (int) Math.ceilDiv((long) repaired * offered, possible);
    }
}
