package com.thenathe.temper.mixin;

import com.thenathe.temper.trading.BookTrades;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WanderingTrader.class)
public abstract class WanderingTraderMixin {
    @Inject(method = "updateTrades", at = @At("TAIL"))
    private void temper$addBook(ServerLevel level, CallbackInfo info) {
        BookTrades.addToWanderingTrader((WanderingTrader) (Object) this);
    }
}
