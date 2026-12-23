package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.thenathe.temper.leveling.AnimalArmorProgress;
import com.thenathe.temper.pinnacle.behaviour.WearlessPinnacles;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.ChangeItemDamage;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Thorns and Soul Speed wear armour as they work, except with a pinnacle. Animals' armour doesn't wear, but still learns from it. */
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

    @WrapWithCondition(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V"))
    private boolean temper$spareItem(ItemStack stack, int wear, ServerLevel level, @Nullable ServerPlayer player, Consumer<ItemStack> onBreak) {
        return !WearlessPinnacles.spares(stack, wear, player);
    }
}
