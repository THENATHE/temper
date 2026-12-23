package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.thenathe.temper.pinnacle.behaviour.WearlessPinnacles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentTarget;
import org.spongepowered.asm.mixin.Mixin;

/** The game's data has Thorns and Soul Speed wear their item with a general effect, which doesn't know whose it is. */
@Mixin(Enchantment.class)
public abstract class WearlessEnchantmentMixin {
    @WrapMethod(method = "doPostAttack(Lnet/minecraft/server/level/ServerLevel;ILnet/minecraft/world/item/enchantment/EnchantedItemInUse;"
            + "Lnet/minecraft/world/item/enchantment/EnchantmentTarget;Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/world/damagesource/DamageSource;)V")
    private void temper$prickWithoutWear(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, EnchantmentTarget target,
            Entity victim, DamageSource source, Operation<Void> original) {
        WearlessPinnacles.run((Enchantment) (Object) this, item.itemStack(),
                () -> original.call(level, enchantmentLevel, item, target, victim, source));
    }

    @WrapMethod(method = "runLocationChangedEffects")
    private void temper$stepWithoutWear(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, LivingEntity entity, Operation<Void> original) {
        WearlessPinnacles.run((Enchantment) (Object) this, item.itemStack(), () -> original.call(level, enchantmentLevel, item, entity));
    }
}
