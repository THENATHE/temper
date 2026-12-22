package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.trading.UnidentifiedBooks;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VillagerTrade.class)
public abstract class VillagerTradeMixin {
    @ModifyReturnValue(method = "getOffer", at = @At("RETURN"))
    private @Nullable MerchantOffer temper$hideEnchantment(@Nullable MerchantOffer offer, LootContext context) {
        if (offer != null && context.getOptional(LootContextParams.THIS_ENTITY) instanceof Villager villager) {
            return UnidentifiedBooks.replace(offer, villager);
        }
        return offer;
    }
}
