package com.thenathe.temper.enchantment;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thenathe.temper.Temper;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;

/**
 * Chills a creature right through, as powder snow does in time. What doesn't freeze in powder snow doesn't freeze here.
 *
 * @param duration seconds before it begins to thaw
 */
public record FreezeEffect(LevelBasedValue duration) implements EnchantmentEntityEffect {
    public static final MapCodec<FreezeEffect> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
            LevelBasedValue.CODEC.fieldOf("duration").forGetter(FreezeEffect::duration)
    ).apply(fields, FreezeEffect::new));

    private static final int TICKS_PER_SECOND = 20;
    /** Outside powder snow the game takes this much of the cold away each tick. */
    private static final int THAWED_PER_TICK = 2;

    public static void register() {
        Registry.register(BuiltInRegistries.ENCHANTMENT_ENTITY_EFFECT_TYPE, Temper.id("freeze"), CODEC);
    }

    @Override
    public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position) {
        if (entity.canFreeze()) {
            int thawing = Math.round(duration.calculate(enchantmentLevel) * TICKS_PER_SECOND * THAWED_PER_TICK);
            entity.setTicksFrozen(Math.max(entity.getTicksFrozen(), entity.getTicksRequiredToFreeze() + thawing));
        }
    }

    @Override
    public MapCodec<FreezeEffect> codec() {
        return CODEC;
    }
}
