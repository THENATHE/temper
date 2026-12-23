package com.thenathe.temper.pinnacle.behaviour;

import com.thenathe.temper.TemperTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;

/** Bane of Arthropods VI: what V does to arthropods, on the creatures in {@code temper:bane_of_arthropods_pinnacle} as well. */
public final class BanePinnacle {
    private static final float DAMAGE = 12.5F;
    private static final int SLOWNESS = 3;
    private static final int LEAST_SLOW_TICKS = 30;
    private static final int MOST_SLOW_TICKS = 70;

    private BanePinnacle() {
    }

    /** Those the game's own effect covers don't get it twice. */
    private static boolean worksOn(ItemStack weapon, Entity victim) {
        return victim.is(TemperTags.BANE_PINNACLE_TARGETS) && !victim.is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)
                && BehaviourPinnacles.has(weapon, Enchantments.BANE_OF_ARTHROPODS);
    }

    public static float damage(ItemStack weapon, Entity victim, float damage) {
        return worksOn(weapon, victim) ? damage + DAMAGE : damage;
    }

    public static void afterHit(ServerLevel level, @Nullable ItemStack weapon, Entity victim, DamageSource source) {
        if (weapon != null && source.isDirect() && victim instanceof LivingEntity target && worksOn(weapon, victim)) {
            int ticks = level.getRandom().nextIntBetweenInclusive(LEAST_SLOW_TICKS, MOST_SLOW_TICKS);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, SLOWNESS), source.getEntity());
        }
    }
}
