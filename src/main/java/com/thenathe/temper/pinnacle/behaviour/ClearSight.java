package com.thenathe.temper.pinnacle.behaviour;

import java.util.Collection;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * The Night Vision that Respiration gives under water, without icon or particles. Being a class of its own tells it from
 * a potion's: that one is never touched, and this one is never saved or handed on.
 */
public final class ClearSight extends MobEffectInstance {
    /** The game's Night Vision flickers in its last ten seconds. Slow servers run behind their clients, hence the margin. */
    private static final int DURATION = 1200;
    private static final int RENEWED_AT = 800;

    ClearSight() {
        super(MobEffects.NIGHT_VISION, DURATION, 0, true, false, false);
    }

    boolean isRunningOut() {
        return endsWithin(RENEWED_AT);
    }

    public static boolean isOn(LivingEntity entity) {
        return entity.getEffect(MobEffects.NIGHT_VISION) instanceof ClearSight;
    }

    /**
     * Whether an effect is this one, as the player's own game knows it, where it is an ordinary effect. Being ambient but
     * without particles tells it apart: beacons and conduits have particles, and potions and commands aren't ambient.
     */
    public static boolean isSentCopy(MobEffectInstance effect) {
        return effect.is(MobEffects.NIGHT_VISION) && effect.isAmbient() && !effect.isVisible() && !effect.showIcon();
    }

    /** Whether {@code effect} is somebody else's Night Vision, which this one has to make way for and not merge with. */
    public static boolean givesWayTo(MobEffectInstance effect) {
        Holder<MobEffect> kind = effect.getEffect();
        return kind.equals(MobEffects.NIGHT_VISION) && !(effect instanceof ClearSight);
    }

    /** The effects that outlast this moment: all but this one. */
    public static Collection<MobEffectInstance> without(Collection<MobEffectInstance> effects) {
        return effects.stream().anyMatch(ClearSight.class::isInstance)
                ? effects.stream().filter(effect -> !(effect instanceof ClearSight)).toList()
                : effects;
    }
}
