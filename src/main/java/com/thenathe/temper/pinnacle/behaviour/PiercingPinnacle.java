package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.enchantment.Enchantments;

/** Piercing V: a bolt that has gone through as many targets as it can drops where it is and doesn't vanish. */
public final class PiercingPinnacle {
    private PiercingPinnacle() {
    }

    /** Whether the bolt leaves its item behind. One that could never be picked up, such as an extra one, doesn't. */
    public static boolean leavesItem(AbstractArrow arrow) {
        return arrow.level() instanceof ServerLevel && arrow.pickup == AbstractArrow.Pickup.ALLOWED
                && arrow.getWeaponItem() != null && BehaviourPinnacles.has(arrow.getWeaponItem(), Enchantments.PIERCING);
    }
}
