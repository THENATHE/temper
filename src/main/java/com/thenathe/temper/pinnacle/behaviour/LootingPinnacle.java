package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;

/**
 * Looting IV: a rare drop is always there. Rare are the drops that a slain creature's loot table rolls as one or none, such as
 * blaze rods, ender pearls and ghast tears. Drops with a larger number and those with a percentage, such as skulls, aren't.
 */
public final class LootingPinnacle {
    private LootingPinnacle() {
    }

    /** @param count what was rolled, before Looting adds to it */
    public static int count(Holder<ContextIntProvider> roll, LootContext context, int count) {
        return count < 1 && isOneOrNone(roll.value()) && isKill(context) ? 1 : count;
    }

    private static boolean isOneOrNone(ContextIntProvider roll) {
        return roll instanceof UniformGenerator range && range.max().value() instanceof ConstantValue(int most) && most == 1;
    }

    /** The weapon that did it counts even if it has left the killer's hand, as a thrown trident has. */
    private static boolean isKill(LootContext context) {
        DamageSource source = context.getOptional(LootContextParams.DAMAGE_SOURCE);
        if (source == null || !(context.getOptional(LootContextParams.ATTACKING_ENTITY) instanceof LivingEntity killer)) {
            return false;
        }
        return source.getWeaponItem() != null && BehaviourPinnacles.has(source.getWeaponItem(), Enchantments.LOOTING)
                || !BehaviourPinnacles.equipped(killer, Enchantments.LOOTING).isEmpty();
    }
}
