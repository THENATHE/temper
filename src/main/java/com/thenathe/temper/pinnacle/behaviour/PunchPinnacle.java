package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** Punch III: arrows shot while sneaking pull their target towards the shooter. */
public final class PunchPinnacle {
    /** An arrow that remembers how it was shot. Not saved: one still in the air when the world closes pushes. */
    public interface Arrow {
        void temper$pull();
    }

    private PunchPinnacle() {
    }

    public static void onShot(AbstractArrow arrow, LivingEntity shooter, ItemStack weapon) {
        if (shooter.isShiftKeyDown() && BehaviourPinnacles.has(weapon, Enchantments.PUNCH)) {
            ((Arrow) arrow).temper$pull();
        }
    }
}
