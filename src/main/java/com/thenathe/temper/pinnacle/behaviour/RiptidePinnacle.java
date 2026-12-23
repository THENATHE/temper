package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Riptide IV: also works out of the water and rain, but weaker. It then has to start from the ground, or it would be a way
 * to fly.
 */
public final class RiptidePinnacle {
    private static final float DRY_STRENGTH = 0.5F;

    private RiptidePinnacle() {
    }

    public static boolean canCharge(ItemStack trident, boolean wet) {
        return wet || BehaviourPinnacles.has(trident, Enchantments.RIPTIDE);
    }

    public static boolean canLaunch(ItemStack trident, Player player, boolean wet) {
        return wet || player.onGround() && BehaviourPinnacles.has(trident, Enchantments.RIPTIDE);
    }

    public static float strength(ItemStack trident, Player player, float strength) {
        return player.isInWaterOrRain() || !BehaviourPinnacles.has(trident, Enchantments.RIPTIDE) ? strength : strength * DRY_STRENGTH;
    }
}
