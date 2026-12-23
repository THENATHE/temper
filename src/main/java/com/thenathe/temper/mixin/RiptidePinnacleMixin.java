package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.pinnacle.behaviour.RiptidePinnacle;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TridentItem.class)
public abstract class RiptidePinnacleMixin {
    @ModifyExpressionValue(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isInWaterOrRain()Z"))
    private boolean temper$chargeOnLand(boolean wet, @Local(argsOnly = true) Player player, @Local(argsOnly = true) InteractionHand hand) {
        return RiptidePinnacle.canCharge(player.getItemInHand(hand), wet);
    }

    @ModifyExpressionValue(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isInWaterOrRain()Z"))
    private boolean temper$launchFromLand(boolean wet, @Local(argsOnly = true) ItemStack trident, @Local Player player) {
        return RiptidePinnacle.canLaunch(trident, player, wet);
    }

    @ModifyExpressionValue(method = "releaseUsing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getTridentSpinAttackStrength("
                    + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)F"))
    private float temper$launchWeaklyFromLand(float strength, @Local(argsOnly = true) ItemStack trident, @Local Player player) {
        return RiptidePinnacle.strength(trident, player, strength);
    }
}
