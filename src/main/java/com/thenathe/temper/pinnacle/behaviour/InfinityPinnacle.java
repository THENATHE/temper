package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** Infinity II: tipped and spectral arrows aren't used up either. */
public final class InfinityPinnacle {
    private InfinityPinnacle() {
    }

    /** @param amount how much of the ammunition a shot would take otherwise */
    public static int ammoUsed(ItemStack weapon, ItemStack ammo, int amount) {
        return amount > 0 && ammo.is(ItemTags.ARROWS) && BehaviourPinnacles.has(weapon, Enchantments.INFINITY) ? 0 : amount;
    }
}
