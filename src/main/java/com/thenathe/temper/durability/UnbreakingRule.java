package com.thenathe.temper.durability;

import java.util.ArrayList;
import java.util.List;

/** Temper's five levels of Unbreaking: each level after the first ignores another quarter of the wear. */
public final class UnbreakingRule {
    public static final int MAX_LEVEL = 5;
    private static final float STEP = 0.25F;
    private static final float TOP_CHANCE_WHEN_WEARING = 0.8F;
    private static final float CHANCE_PAST_TOP_WHEN_WEARING = 0.85F;

    private UnbreakingRule() {
    }

    /** The chance that one point of wear is ignored. */
    public static float chanceToIgnore(int level, boolean fiveNeverWears) {
        if (level < MAX_LEVEL || fiveNeverWears) {
            return Math.clamp((level - 1) * STEP, 0.0F, 1.0F);
        }
        return level == MAX_LEVEL ? TOP_CHANCE_WHEN_WEARING : CHANCE_PAST_TOP_WHEN_WEARING;
    }

    /** The chances for levels I to V, in order. */
    static List<Float> chances(boolean fiveNeverWears) {
        List<Float> chances = new ArrayList<>();
        for (int level = 1; level <= MAX_LEVEL; level++) {
            chances.add(chanceToIgnore(level, fiveNeverWears));
        }
        return chances;
    }
}
