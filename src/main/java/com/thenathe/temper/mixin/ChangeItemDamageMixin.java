package com.thenathe.temper.mixin;

import com.thenathe.temper.leveling.AnimalArmorProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.ChangeItemDamage;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Thorns and Soul Speed wear armour as they work. Horse and nautilus armour can't wear, but still learns from it. */
@Mixin(ChangeItemDamage.class)
public abstract class ChangeItemDamageMixin {
    @Shadow
    @Final
    private LevelBasedValue amount;

    @Inject(method = "apply", at = @At("HEAD"))
    private void temper$teachAnimalArmor(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position,
            CallbackInfo callback) {
        AnimalArmorProgress.onWork(item, (int) amount.calculate(enchantmentLevel));
    }
}
