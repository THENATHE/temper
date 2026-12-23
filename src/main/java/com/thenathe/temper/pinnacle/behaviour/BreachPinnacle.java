package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** Breach V: a blocked hit puts the shield out of action, for as long as an axe does. */
public final class BreachPinnacle {
    private static final float SECONDS = 5;

    private BreachPinnacle() {
    }

    public static float secondsWithoutShield(ItemStack weapon, float seconds) {
        return BehaviourPinnacles.has(weapon, Enchantments.BREACH) ? Math.max(seconds, SECONDS) : seconds;
    }
}
