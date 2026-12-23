package com.thenathe.temper.mixin;

import com.thenathe.temper.pinnacle.behaviour.QuickChargePinnacle;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class QuickChargePinnacleMixin {
    @Unique
    private int temper$ticksLoading;

    @Inject(method = "tick", at = @At("TAIL"))
    private void temper$reloadOffHand(CallbackInfo callback) {
        Player player = (Player) (Object) this;
        if (!player.level().isClientSide()) {
            temper$ticksLoading = QuickChargePinnacle.reload(player, temper$ticksLoading);
        }
    }
}
