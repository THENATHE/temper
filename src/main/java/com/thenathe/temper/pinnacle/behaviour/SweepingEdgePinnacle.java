package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** Sweeping Edge IV: after a sweep the next attack is ready sooner. */
public final class SweepingEdgePinnacle {
    /** Any less and a sword would be ready before the creatures it swept can be hurt again. */
    private static final float DELAY = 0.8F;
    /** The attack and the swing that comes with it reach the server one after the other. */
    private static final int TICKS_OF_ONE_ATTACK = 2;

    private SweepingEdgePinnacle() {
    }

    public static float attackDelay(ItemStack weapon, boolean afterSweep, float delay) {
        return afterSweep && BehaviourPinnacles.has(weapon, Enchantments.SWEEPING_EDGE) ? delay * DELAY : delay;
    }

    public static boolean isSameAttack(int sweptAt, int now) {
        return now - sweptAt <= TICKS_OF_ONE_ATTACK;
    }
}
