package com.thenathe.temper.history;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.mixin.ServerPlayerGameModeAccessor;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Counts what named items do. Blocks and kills are held here for a few seconds and then written to the item in one go.
 * That has to happen before the item goes anywhere, because moving it can leave the counted stack empty.
 */
public final class HistoryKeeper {
    private static final int TICKS_BETWEEN_WRITES = 100;

    private static final class Count {
        private int blocks;
        private int kills;
    }

    /** What a player's items have still to be given, and since when. */
    private record Unwritten(int since, Map<ItemStack, Count> items) {
        private boolean isDue(int tick) {
            return tick - since >= TICKS_BETWEEN_WRITES;
        }
    }

    private static final Map<UUID, Unwritten> UNWRITTEN = new HashMap<>();

    private HistoryKeeper() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(HistoryKeeper::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> write(listener.player));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> server.getPlayerList().getPlayers().forEach(HistoryKeeper::write));
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player) {
                write(player);
            }
            return true;
        });
    }

    public static boolean isOn() {
        return TemperConfig.get(Settings.ITEM_HISTORY);
    }

    private static boolean counts(ItemStack stack) {
        return isOn() && ItemHistory.isKeptFor(stack);
    }

    public static void countBlock(ServerPlayer player, ItemStack tool) {
        if (counts(tool)) {
            count(player, tool).blocks++;
            // The tool changes at this moment anyway. At any other the client would start the next block over.
            if (UNWRITTEN.get(player.getUUID()).isDue(player.level().getServer().getTickCount())) {
                write(player);
            }
        }
    }

    public static void countKill(ServerPlayer player, ItemStack weapon) {
        if (counts(weapon)) {
            count(player, weapon).kills++;
        }
    }

    private static Count count(ServerPlayer player, ItemStack stack) {
        return UNWRITTEN.computeIfAbsent(player.getUUID(), id -> new Unwritten(player.level().getServer().getTickCount(), new IdentityHashMap<>()))
                .items().computeIfAbsent(stack, item -> new Count());
    }

    private static void tick(MinecraftServer server) {
        if (UNWRITTEN.isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Unwritten unwritten = UNWRITTEN.get(player.getUUID());
            if (unwritten == null) {
                continue;
            }
            boolean isMining = ((ServerPlayerGameModeAccessor) player.gameMode).temper$isDestroyingBlock();
            if (unwritten.isDue(server.getTickCount()) && !isMining
                    || unwritten.items().keySet().stream().anyMatch(stack -> !isInHand(player, stack))) {
                write(player);
            }
        }
    }

    private static boolean isInHand(ServerPlayer player, ItemStack stack) {
        return stack == player.getMainHandItem() || stack == player.getOffhandItem();
    }

    /** Gives the player's items what was counted for them. */
    public static void write(ServerPlayer player) {
        Unwritten unwritten = UNWRITTEN.remove(player.getUUID());
        if (unwritten == null) {
            return;
        }
        unwritten.items().forEach((stack, count) -> {
            if (ItemHistory.isKeptFor(stack)) {
                ItemHistory.change(stack, history -> history.withUse(count.blocks, count.kills));
            }
        });
    }

    /** The item was worn out and stays, broken. */
    public static void noteBreak(ItemStack stack) {
        if (counts(stack)) {
            ItemHistory.change(stack, ItemHistory::withBreak);
        }
    }

    /** An item was repaired by hand, wherever that was done. What experience orbs do on their own doesn't count. */
    public static void noteRepair(ItemStack stack) {
        if (counts(stack)) {
            ItemHistory.change(stack, ItemHistory::withRepair);
        }
    }

    /** An anvil made {@code result} out of {@code input}, perhaps with a new name. */
    public static void noteAnvil(ItemStack input, ItemStack result, Player player) {
        if (!counts(result)) {
            return;
        }
        if (!input.getHoverName().equals(result.getHoverName())) {
            ItemHistory.change(result, history -> history.withName(player.getPlainTextName()));
        }
        if (result.getDamageValue() < input.getDamageValue()) {
            noteRepair(result);
        }
    }
}
