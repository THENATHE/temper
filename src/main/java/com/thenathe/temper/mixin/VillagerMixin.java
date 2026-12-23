package com.thenathe.temper.mixin;

import com.thenathe.temper.trading.BookTrades;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public abstract class VillagerMixin {
    /** Before the villager works out its discounts for whoever is trading, so that they apply to the book too. */
    @Inject(method = "updateTrades", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/entity/npc/villager/Villager;addOffersFromTradeSet(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/trading/MerchantOffers;Lnet/minecraft/resources/ResourceKey;)V"))
    private void temper$addBook(ServerLevel level, CallbackInfo info) {
        BookTrades.addToVillager((Villager) (Object) this);
    }
}
