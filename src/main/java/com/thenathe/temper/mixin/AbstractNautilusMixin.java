package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.nautilus.AbstractNautilus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Nautiluses swim in their own way, which leaves out what Depth Strider changes for everyone else. */
@Mixin(AbstractNautilus.class)
public abstract class AbstractNautilusMixin {
    /** What Depth Strider III adds. They are fast swimmers already, so it does less than for animals that walk. */
    @Unique
    private static final float SHARE_AT_FULL_EFFICIENCY = 0.3F;

    @ModifyExpressionValue(method = "travelInWater", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/nautilus/AbstractNautilus;getSpeed()F"))
    private float temper$swimFaster(float speed) {
        double efficiency = ((AbstractNautilus) (Object) this).getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
        return speed * (1 + SHARE_AT_FULL_EFFICIENCY * (float) efficiency);
    }
}
