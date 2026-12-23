package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.WolfArmor;
import com.thenathe.temper.leveling.AnimalArmorProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * In the game wolf armour takes a hit in the wolf's place, so what protects the wolf has to spare the armour. Armour that
 * never wears doesn't do that: the wolf takes the hit itself, less what the armour's points and enchantments hold off.
 */
@Mixin(Wolf.class)
public abstract class WolfMixin {
    @ModifyReturnValue(method = "canArmorAbsorb", at = @At("RETURN"))
    private boolean temper$leaveHitToWolf(boolean absorbs) {
        return absorbs && !WolfArmor.neverWears(((Wolf) (Object) this).getBodyArmorItem());
    }

    @WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;ceil(F)I"))
    private int temper$protectArmor(float damage, Operation<Integer> original, @Local(argsOnly = true) ServerLevel level,
            @Local(argsOnly = true) DamageSource source) {
        if (!TemperConfig.get(Settings.ANIMAL_ARMOR_ENCHANTMENTS) || source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) {
            return original.call(damage);
        }
        float protection = EnchantmentHelper.getDamageProtection(level, (Wolf) (Object) this, source);
        return original.call(CombatRules.getDamageAfterMagicAbsorb(damage, protection));
    }

    /** The wear itself brings progress; this only tells the owner about it. */
    @WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
    private void temper$announceProgress(ItemStack armor, int wear, LivingEntity wolf, EquipmentSlot slot, Operation<Void> original) {
        ItemEnchantments before = armor.getEnchantments();
        original.call(armor, wear, wolf, slot);
        AnimalArmorProgress.announce(wolf, armor, before);
    }
}
