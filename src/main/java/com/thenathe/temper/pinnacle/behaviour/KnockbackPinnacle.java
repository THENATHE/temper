package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

/** Knockback III: a target that is knocked back is thrown up too, about three blocks in all. */
public final class KnockbackPinnacle {
    private static final double LIFT = 0.35;

    private KnockbackPinnacle() {
    }

    public static void knockBack(ItemStack weapon, LivingEntity target, Runnable knockback) {
        Vec3 before = target.getDeltaMovement();
        knockback.run();
        // Something that can't be knocked back stays where it is.
        if (!target.level().isClientSide() && !before.equals(target.getDeltaMovement()) && BehaviourPinnacles.has(weapon, Enchantments.KNOCKBACK)) {
            target.push(0, LIFT, 0);
        }
    }
}
