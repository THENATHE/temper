package com.thenathe.temper.mixin;

import com.thenathe.temper.pinnacle.behaviour.FishingPinnacles;
import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LootTable.class)
public abstract class FishingLootMixin {
    @Inject(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true)
    private void temper$treasureInsteadOfJunk(LootContext context, Consumer<ItemStack> output, CallbackInfo callback) {
        LootTable treasure = FishingPinnacles.treasureInsteadOf((LootTable) (Object) this, context);
        if (treasure != null) {
            treasure.getRandomItemsRaw(context, output);
            callback.cancel();
        }
    }
}
