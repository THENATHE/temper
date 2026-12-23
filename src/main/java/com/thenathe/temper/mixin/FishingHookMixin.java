package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.enchantment.FishingEnchantments;
import com.thenathe.temper.pinnacle.behaviour.FishingPinnacles;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
    @WrapOperation(method = "retrieve", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;"
            + "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> temper$catchTwice(LootTable table, LootParams params, Operation<ObjectArrayList<ItemStack>> original,
            @Local(argsOnly = true) ItemStack rod) {
        return FishingEnchantments.withSecondCatch(original.call(table, params), rod, ((FishingHook) (Object) this).getRandom(),
                () -> original.call(table, params));
    }

    /** Only what flies to the player is cooked, so advancements and statistics still see the fish. */
    @ModifyArg(method = "retrieve", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V"))
    private ItemStack temper$sear(ItemStack caught, @Local(argsOnly = true) ItemStack rod) {
        return FishingEnchantments.sear(caught, rod, (FishingHook) (Object) this);
    }

    @ModifyExpressionValue(method = "shouldStopFishing", at = @At(value = "CONSTANT", args = "doubleValue=1024.0"))
    private double temper$lengthenLine(double lengthSquared, @Local(argsOnly = true) Player owner) {
        return FishingEnchantments.lineLengthSquared(lengthSquared, owner);
    }

    @ModifyExpressionValue(method = "catchingFish", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;canSeeSky(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean temper$biteUnderRoof(boolean canSeeSky) {
        return canSeeSky || FishingPinnacles.ignoresRoof((FishingHook) (Object) this);
    }
}
