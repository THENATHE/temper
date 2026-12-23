package com.thenathe.temper.mixin;

import com.thenathe.temper.deeds.Deed;
import com.thenathe.temper.deeds.Deeds;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FishingHook.class)
public abstract class DeedFishingHookMixin {
    @Shadow
    public abstract @Nullable Player getPlayerOwner();

    @Inject(method = "retrieve", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private void temper$reportCatch(ItemStack rod, CallbackInfoReturnable<Integer> callback) {
        Deeds.report(Deed.CATCH, rod, 1, getPlayerOwner());
    }
}
