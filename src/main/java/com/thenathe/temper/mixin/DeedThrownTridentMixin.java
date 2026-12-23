package com.thenathe.temper.mixin;

import com.thenathe.temper.deeds.Deed;
import com.thenathe.temper.deeds.Deeds;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ThrownTrident.class)
public abstract class DeedThrownTridentMixin {
    /** Before it goes into the inventory, which may hold a copy afterwards. Without room it is asked again every tick. */
    @Inject(method = "tryPickup", at = @At("HEAD"))
    private void temper$reportReturn(Player player, CallbackInfoReturnable<Boolean> callback) {
        ThrownTrident trident = (ThrownTrident) (Object) this;
        if (trident.isNoPhysics() && trident.getOwner() == player && player.getInventory().getFreeSlot() >= 0) {
            Deeds.report(Deed.TRIDENT_RETURN, trident.getWeaponItem(), 1, player);
        }
    }
}
