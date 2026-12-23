package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantments;

/** Aqua Affinity II: mining off the ground is as fast as on it. Efficiency VI: so is mining under water. */
public final class MiningPinnacles {
    private MiningPinnacles() {
    }

    public static boolean isSteadyOffTheGround(Player player) {
        return !BehaviourPinnacles.equipped(player, Enchantments.AQUA_AFFINITY).isEmpty();
    }

    /** @param speed what being under water does to the speed of mining; anything that makes it faster still counts */
    public static double underWater(Player player, double speed) {
        return speed < 1 && BehaviourPinnacles.has(player.getInventory().getSelectedItem(), Enchantments.EFFICIENCY) ? 1 : speed;
    }
}
