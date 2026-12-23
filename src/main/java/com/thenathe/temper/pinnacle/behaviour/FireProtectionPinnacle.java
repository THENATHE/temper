package com.thenathe.temper.pinnacle.behaviour;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.SharedConstants;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantments;

/** Fire Protection V: touching lava gives a few seconds in which no fire hurts, and then not again for a while. */
public final class FireProtectionPinnacle {
    /** In game time. Kept with the wearer, so neither another piece of armour nor joining again shortens the wait. */
    private record Shelter(long until, long readyAt) {
        private static final Codec<Shelter> CODEC = RecordCodecBuilder.create(fields -> fields.group(
                Codec.LONG.fieldOf("until").forGetter(Shelter::until),
                Codec.LONG.fieldOf("ready_at").forGetter(Shelter::readyAt)
        ).apply(fields, Shelter::new));
    }

    private static final AttachmentType<Shelter> SHELTER = AttachmentRegistry.createPersistent(Temper.id("lava_shelter"), Shelter.CODEC);

    private FireProtectionPinnacle() {
    }

    static void register() {
        // Loading the class registers the attachment.
    }

    private static boolean wears(LivingEntity entity) {
        return !BehaviourPinnacles.equipped(entity, Enchantments.FIRE_PROTECTION).isEmpty();
    }

    /** Lava is about to burn someone. Starts the shelter if it is ready, and says whether they are in it. */
    public static boolean sheltersFromLava(LivingEntity entity) {
        if (entity.level().isClientSide() || !wears(entity)) {
            return false;
        }
        long now = entity.level().getGameTime();
        Shelter shelter = entity.getAttached(SHELTER);
        if (shelter != null && now < shelter.readyAt()) {
            return now < shelter.until();
        }
        if (!needsShelter(entity)) {
            return false;
        }
        long until = now + (long) TemperConfig.get(Settings.FIRE_PROTECTION_LAVA_SECONDS) * SharedConstants.TICKS_PER_SECOND;
        long readyAt = until + (long) TemperConfig.get(Settings.FIRE_PROTECTION_LAVA_COOLDOWN) * SharedConstants.TICKS_PER_SECOND;
        entity.setAttached(SHELTER, new Shelter(until, readyAt));
        entity.level().playSound(null, entity.blockPosition(), SoundEvents.FIRE_EXTINGUISH, entity.getSoundSource(), 0.7F, 0.8F);
        return true;
    }

    /** Whoever lava can't hurt anyway keeps theirs for later. */
    private static boolean needsShelter(LivingEntity entity) {
        return entity.isAlive() && !entity.isSpectator() && !entity.fireImmune() && !entity.hasEffect(MobEffects.FIRE_RESISTANCE)
                && !(entity instanceof Player player && player.getAbilities().invulnerable);
    }

    public static boolean isImmune(LivingEntity entity, DamageSource source) {
        if (!source.is(DamageTypeTags.IS_FIRE)) {
            return false;
        }
        Shelter shelter = entity.getAttached(SHELTER);
        return shelter != null && entity.level().getGameTime() < shelter.until() && wears(entity);
    }
}
