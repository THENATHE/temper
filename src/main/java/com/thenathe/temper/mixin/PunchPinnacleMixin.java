package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.pinnacle.behaviour.PunchPinnacle;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileWeaponItem.class)
public abstract class PunchPinnacleMixin {
    @ModifyReturnValue(method = "createProjectile", at = @At("RETURN"))
    private Projectile temper$rememberSneaking(Projectile projectile, Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean isCrit) {
        if (projectile instanceof AbstractArrow arrow) {
            PunchPinnacle.onShot(arrow, shooter, weapon);
        }
        return projectile;
    }
}
