package com.thenathe.temper.mixin;

import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Projectile.class)
public interface ProjectileAccessor {
    /** Until it is true a projectile can't hit its owner. */
    @Accessor("leftOwner")
    void temper$setLeftOwner(boolean leftOwner);
}
