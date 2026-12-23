package com.thenathe.temper.mixin;

import com.thenathe.temper.history.HistoryKeeper;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Everything a player can do that takes an item out of their hand, so that what it did is written on it first. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class HistoryPacketListenerMixin {
    /** Right after the game has made sure that this is the server's thread. */
    private static final String ON_SERVER_THREAD = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread("
            + "Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V";

    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleContainerClick", at = @At(value = "INVOKE", target = ON_SERVER_THREAD, shift = At.Shift.AFTER))
    private void temper$writeBeforeClick(ServerboundContainerClickPacket packet, CallbackInfo callback) {
        HistoryKeeper.write(player);
    }

    @Inject(method = "handleUseItemOn", at = @At(value = "INVOKE", target = ON_SERVER_THREAD, shift = At.Shift.AFTER))
    private void temper$writeBeforeUse(ServerboundUseItemOnPacket packet, CallbackInfo callback) {
        HistoryKeeper.write(player);
    }

    @Inject(method = "handleUseItem", at = @At(value = "INVOKE", target = ON_SERVER_THREAD, shift = At.Shift.AFTER))
    private void temper$writeBeforeUseInAir(ServerboundUseItemPacket packet, CallbackInfo callback) {
        HistoryKeeper.write(player);
    }

    @Inject(method = "handleInteract", at = @At(value = "INVOKE", target = ON_SERVER_THREAD, shift = At.Shift.AFTER))
    private void temper$writeBeforeInteraction(ServerboundInteractPacket packet, CallbackInfo callback) {
        HistoryKeeper.write(player);
    }

    /** Dropping the item, swapping hands and letting go of a trident, but not mining. */
    @Inject(method = "handlePlayerAction", at = @At(value = "INVOKE", target = ON_SERVER_THREAD, shift = At.Shift.AFTER))
    private void temper$writeBeforeAction(ServerboundPlayerActionPacket packet, CallbackInfo callback) {
        switch (packet.getAction()) {
            case DROP_ITEM, DROP_ALL_ITEMS, SWAP_ITEM_WITH_OFFHAND, RELEASE_USE_ITEM -> HistoryKeeper.write(player);
            default -> {
            }
        }
    }
}
