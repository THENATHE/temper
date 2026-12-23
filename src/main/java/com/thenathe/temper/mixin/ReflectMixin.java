package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.enchantment.ShieldEnchantments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Tridents bounce off in code of their own, so a thrower's trident is never turned against them. */
@Mixin(AbstractArrow.class)
public abstract class ReflectMixin implements ShieldEnchantments.BlockedArrow {
    @Unique
    private int temper$reflect;

    @Override
    public void temper$setReflect(int level) {
        temper$reflect = level;
    }

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;"
            + "deflect(Lnet/minecraft/world/entity/projectile/ProjectileDeflection;Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/world/entity/EntityReference;ZD)Z"))
    private boolean temper$reflect(AbstractArrow arrow, ProjectileDeflection deflection, Entity defender, EntityReference<Entity> owner,
            boolean byAttack, double power, Operation<Boolean> original) {
        int level = temper$reflect;
        temper$reflect = 0;
        if (level > 0) {
            ShieldEnchantments.reflect(arrow, defender, level);
            return true;
        }
        return original.call(arrow, deflection, defender, owner, byAttack, power);
    }
}
