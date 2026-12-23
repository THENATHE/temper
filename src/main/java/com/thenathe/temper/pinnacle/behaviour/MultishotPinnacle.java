package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** Multishot II: two more bolts than the enchantment gives, spread wider so that they are as far apart as before. */
public final class MultishotPinnacle {
    private static final int EXTRA_BOLTS = 2;
    private static final float EXTRA_SPREAD = 10;

    private MultishotPinnacle() {
    }

    public static int bolts(ItemStack weapon, int bolts) {
        return BehaviourPinnacles.has(weapon, Enchantments.MULTISHOT) ? bolts + EXTRA_BOLTS : bolts;
    }

    public static float spread(ItemStack weapon, float degrees) {
        return BehaviourPinnacles.has(weapon, Enchantments.MULTISHOT) ? degrees + EXTRA_SPREAD : degrees;
    }
}
