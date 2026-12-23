package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.trident.ReturnsToSlot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.TridentItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TridentItem.class)
public abstract class TridentItemMixin {
    @ModifyExpressionValue(method = "releaseUsing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/Projectile;spawnProjectileFromRotation(Lnet/minecraft/world/entity/projectile/Projectile$ProjectileFactory;"
                    + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;FFF)"
                    + "Lnet/minecraft/world/entity/projectile/Projectile;"))
    private Projectile temper$rememberSlot(Projectile trident, @Local Player player) {
        if (trident instanceof ReturnsToSlot thrown) {
            boolean fromMainHand = player.getUsedItemHand() == InteractionHand.MAIN_HAND;
            thrown.temper$setSlot(fromMainHand ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND);
        }
        return trident;
    }
}
