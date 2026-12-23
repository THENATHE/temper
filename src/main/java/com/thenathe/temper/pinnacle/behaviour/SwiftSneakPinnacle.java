package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantments;

/** Swift Sneak IV: steps at any speed make no vibration. Landing, swimming and everything else still do. */
public final class SwiftSneakPinnacle {
    private SwiftSneakPinnacle() {
    }

    public static boolean stepsSilently(Entity entity) {
        return entity instanceof LivingEntity wearer && !BehaviourPinnacles.equipped(wearer, Enchantments.SWIFT_SNEAK).isEmpty();
    }
}
