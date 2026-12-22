package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.thenathe.temper.durability.BrokenItems;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @ModifyExpressionValue(method = "isSweepAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean temper$dontSweepWhenBroken(boolean isSword) {
        return isSword && !BrokenItems.isBroken(((Player) (Object) this).getMainHandItem());
    }

    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void temper$keepBrokenToolFromCreature(Entity entity, InteractionHand hand, Vec3 location,
            CallbackInfoReturnable<InteractionResult> callback) {
        Player player = (Player) (Object) this;
        ItemStack held = player.getItemInHand(hand);
        boolean isBrokenScraper = entity instanceof CopperGolem && held.is(ItemTags.AXES) && BrokenItems.isBroken(held);
        if (!player.isSpectator() && (isBrokenScraper || BrokenItems.isBrokenHandTool(held))) {
            callback.setReturnValue(InteractionResult.PASS);
        }
    }
}
