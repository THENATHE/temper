package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.thenathe.temper.deeds.Deed;
import com.thenathe.temper.deeds.Deeds;
import com.thenathe.temper.trident.ReturnsToSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ThrownTrident.class)
public abstract class DeedThrownTridentMixin {
    /**
     * Before it goes into the inventory, which may hold a copy afterwards. Without room it is asked again every tick. This
     * goes around everything else that has a say, such as the return to the slot it came from.
     */
    @WrapMethod(method = "tryPickup")
    private boolean temper$reportReturn(Player player, Operation<Boolean> original) {
        ThrownTrident trident = (ThrownTrident) (Object) this;
        if (trident.isNoPhysics() && trident.getOwner() == player && temper$hasRoom(trident, player)) {
            Deeds.report(Deed.TRIDENT_RETURN, trident.getWeaponItem(), 1, player);
        }
        return original.call(player);
    }

    /** The game doesn't count the off hand as a free slot, but a trident thrown from there goes back to it. */
    @Unique
    private static boolean temper$hasRoom(ThrownTrident trident, Player player) {
        return player.getInventory().getFreeSlot() >= 0 || ((ReturnsToSlot) trident).temper$fitsItsSlot(player);
    }
}
