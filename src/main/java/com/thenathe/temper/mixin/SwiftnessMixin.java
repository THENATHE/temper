package com.thenathe.temper.mixin;

import com.thenathe.temper.enchantment.Swiftness;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class SwiftnessMixin {
    @Unique
    private final Swiftness.Journey temper$journey = new Swiftness.Journey();

    @Inject(method = "tick", at = @At("TAIL"))
    private void temper$watchTravel(CallbackInfo callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level() instanceof ServerLevel) {
            Swiftness.tick(self, temper$journey);
        }
    }
}
