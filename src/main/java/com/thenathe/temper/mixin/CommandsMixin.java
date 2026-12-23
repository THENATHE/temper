package com.thenathe.temper.mixin;

import com.thenathe.temper.network.TemperNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
public abstract class CommandsMixin {
    @Inject(method = "sendCommands", at = @At("TAIL"))
    private void temper$sendAccess(ServerPlayer player, CallbackInfo callback) {
        // The game also does this while a player is still joining, before anything else can be sent to them.
        if (player.connection != null) {
            TemperNetworking.sendAccess(player);
        }
    }
}
