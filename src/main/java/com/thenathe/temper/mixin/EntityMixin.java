package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.durability.BrokenItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game throws broken items away instead of dropping them. Temper leaves broken items about, and those must drop. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @ModifyExpressionValue(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isBroken()Z"))
    private boolean temper$dropBrokenItems(boolean isBroken) {
        return false;
    }

    /** Shears cut leads and take off saddles. Broken ones don't, and the hand does what it would otherwise do. */
    @ModifyExpressionValue(method = "interact", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private boolean temper$dontCutWithBrokenShears(boolean isShears, @Local(argsOnly = true) Player player, @Local(argsOnly = true) InteractionHand hand) {
        return isShears && !BrokenItems.isBroken(player.getItemInHand(hand));
    }
}
