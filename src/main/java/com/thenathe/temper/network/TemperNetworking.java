package com.thenathe.temper.network;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.Temper;
import com.thenathe.temper.config.SettingValues;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.ArrayList;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/** The messages Temper sends: the server's settings, a level gained, and what the player picks at the table or swaps. */
public final class TemperNetworking {
    private static final Gson GSON = new Gson();
    private static final int MAX_JSON_LENGTH = 1 << 18;

    public record SettingsPayload(String json) implements CustomPacketPayload {
        public static final Type<SettingsPayload> TYPE = new Type<>(Temper.id("settings"));
        static final StreamCodec<RegistryFriendlyByteBuf, SettingsPayload> CODEC =
                ByteBufCodecs.stringUtf8(MAX_JSON_LENGTH).<RegistryFriendlyByteBuf>cast().map(SettingsPayload::new, SettingsPayload::json);

        public SettingValues values() {
            return SettingValues.read(TemperConfig.parse(json), new ArrayList<>());
        }

        @Override
        public Type<SettingsPayload> type() {
            return TYPE;
        }
    }

    public record LevelUpPayload(Holder<Enchantment> enchantment, int level, Component itemName, Component enchantmentName) implements CustomPacketPayload {
        public static final Type<LevelUpPayload> TYPE = new Type<>(Temper.id("level_up"));
        static final StreamCodec<RegistryFriendlyByteBuf, LevelUpPayload> CODEC = StreamCodec.composite(
                Enchantment.STREAM_CODEC, LevelUpPayload::enchantment,
                ByteBufCodecs.VAR_INT, LevelUpPayload::level,
                ComponentSerialization.TRUSTED_STREAM_CODEC, LevelUpPayload::itemName,
                ComponentSerialization.TRUSTED_STREAM_CODEC, LevelUpPayload::enchantmentName,
                LevelUpPayload::new);

        @Override
        public Type<LevelUpPayload> type() {
            return TYPE;
        }
    }

    /**
     * The player clicked an enchantment in the table screen. The server works out what that means and whether it's allowed.
     *
     * @param cursed whether the screen said that a curse comes with it
     */
    public record ChooseEnchantmentPayload(int containerId, Holder<Enchantment> enchantment, boolean cursed) implements CustomPacketPayload {
        public static final Type<ChooseEnchantmentPayload> TYPE = new Type<>(Temper.id("choose_enchantment"));
        static final StreamCodec<RegistryFriendlyByteBuf, ChooseEnchantmentPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.CONTAINER_ID, ChooseEnchantmentPayload::containerId,
                Enchantment.STREAM_CODEC, ChooseEnchantmentPayload::enchantment,
                ByteBufCodecs.BOOL, ChooseEnchantmentPayload::cursed,
                ChooseEnchantmentPayload::new);

        @Override
        public Type<ChooseEnchantmentPayload> type() {
            return TYPE;
        }
    }

    /** The player wants a resting enchantment made active. {@code slot} is one of the open menu's or {@link EnchantmentSwaps#HELD}. */
    public record SwapEnchantmentPayload(int containerId, int slot, Holder<Enchantment> enchantment) implements CustomPacketPayload {
        public static final Type<SwapEnchantmentPayload> TYPE = new Type<>(Temper.id("swap_enchantment"));
        static final StreamCodec<RegistryFriendlyByteBuf, SwapEnchantmentPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.CONTAINER_ID, SwapEnchantmentPayload::containerId,
                ByteBufCodecs.VAR_INT, SwapEnchantmentPayload::slot,
                Enchantment.STREAM_CODEC, SwapEnchantmentPayload::enchantment,
                SwapEnchantmentPayload::new);

        @Override
        public Type<SwapEnchantmentPayload> type() {
            return TYPE;
        }
    }

    private TemperNetworking() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(SettingsPayload.TYPE, SettingsPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(LevelUpPayload.TYPE, LevelUpPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ChooseEnchantmentPayload.TYPE, ChooseEnchantmentPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SwapEnchantmentPayload.TYPE, SwapEnchantmentPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SwapEnchantmentPayload.TYPE,
                (swap, context) -> EnchantmentSwaps.request(context.player(), swap.containerId(), swap.slot(), swap.enchantment()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendSettings(handler.player));
        ServerPlayNetworking.registerGlobalReceiver(ChooseEnchantmentPayload.TYPE, (choice, context) -> {
            ServerPlayer player = context.player();
            if (player.containerMenu instanceof TemperTableMenu table && table.containerId == choice.containerId() && !player.isSpectator()) {
                table.choose(player, choice.enchantment(), choice.cursed());
            }
        });
    }

    public static void sendSettingsToAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(TemperNetworking::sendSettings);
    }

    private static void sendSettings(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, SettingsPayload.TYPE)) {
            ServerPlayNetworking.send(player, new SettingsPayload(GSON.toJson(TemperConfig.values().writeInto(new JsonObject()))));
        }
    }

    public static void sendLevelUp(ServerPlayer player, ItemProgress.LevelUp levelUp, ItemStack stack) {
        if (ServerPlayNetworking.canSend(player, LevelUpPayload.TYPE)) {
            ServerPlayNetworking.send(player, new LevelUpPayload(levelUp.enchantment(), levelUp.level(), stack.getHoverName(),
                    EnchantmentNames.full(stack, levelUp.enchantment(), levelUp.level())));
        }
    }
}
