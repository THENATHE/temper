package com.thenathe.temper.trident;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect;
import net.minecraft.world.level.storage.loot.LootContext;
import org.apache.commons.lang3.mutable.MutableFloat;

/** Impaling hurts whatever is in water or rain, not only what lives in water. */
public final class WetImpaling {
    private WetImpaling() {
    }

    /** @param damage what the weapon does with everything the game counted */
    public static float addTo(float damage, ServerLevel level, ItemStack weapon, Entity victim, DamageSource source) {
        if (!TemperConfig.get(Settings.IMPALING_HURTS_WET_TARGETS) || !victim.isInWaterOrRain()) {
            return damage;
        }
        MutableFloat total = new MutableFloat(damage);
        EnchantmentHelper.runIterationOnItem(weapon, (enchantment, enchantmentLevel) -> {
            if (enchantment.is(Enchantments.IMPALING)) {
                addWhatTheGameLeftOut(total, level, enchantment, enchantmentLevel, victim, source);
            }
        });
        return total.floatValue();
    }

    private static void addWhatTheGameLeftOut(MutableFloat total, ServerLevel level, Holder<Enchantment> impaling, int enchantmentLevel,
            Entity victim, DamageSource source) {
        LootContext context = Enchantment.damageContext(level, enchantmentLevel, victim, source);
        for (ConditionalEffect<EnchantmentValueEffect> effect : impaling.value().getEffects(EnchantmentEffectComponents.DAMAGE)) {
            if (!effect.matches(context)) {
                total.setValue(effect.effect().process(enchantmentLevel, victim.getRandom(), total.floatValue()));
            }
        }
    }
}
