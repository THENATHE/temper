package com.thenathe.temper.network;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.Temper;
import com.thenathe.temper.config.SettingChanges;
import com.thenathe.temper.config.SettingValues;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.table.TemperTableMenu;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/** The messages Temper sends: the server's settings and changes to them, what happened to an item, and what the player picks at the table or swaps. */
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

    /** The player wants an enchantment switched off. {@link SwapEnchantmentPayload} switches it on again, and has the same slots. */
    public record SwitchOffEnchantmentPayload(int containerId, int slot, Holder<Enchantment> enchantment) implements CustomPacketPayload {
        public static final Type<SwitchOffEnchantmentPayload> TYPE = new Type<>(Temper.id("switch_off_enchantment"));
        static final StreamCodec<RegistryFriendlyByteBuf, SwitchOffEnchantmentPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.CONTAINER_ID, SwitchOffEnchantmentPayload::containerId,
                ByteBufCodecs.VAR_INT, SwitchOffEnchantmentPayload::slot,
                Enchantment.STREAM_CODEC, SwitchOffEnchantmentPayload::enchantment,
                SwitchOffEnchantmentPayload::new);

        @Override
        public Type<SwitchOffEnchantmentPayload> type() {
            return TYPE;
        }
    }

    /** Something small happened that the player's game can play a sound for. */
    public enum Feedback {
        REPAIRED,
        /** Repaired after it was broken. */
        RESTORED,
        /** Ready for a pinnacle upgrade. */
        READY;

        private static final StreamCodec<ByteBuf, Feedback> CODEC =
                ByteBufCodecs.idMapper(ByIdMap.continuous(Feedback::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Feedback::ordinal);
    }

    public record FeedbackPayload(Feedback feedback, Component itemName) implements CustomPacketPayload {
        public static final Type<FeedbackPayload> TYPE = new Type<>(Temper.id("feedback"));
        static final StreamCodec<RegistryFriendlyByteBuf, FeedbackPayload> CODEC = StreamCodec.composite(
                Feedback.CODEC, FeedbackPayload::feedback,
                ComponentSerialization.TRUSTED_STREAM_CODEC, FeedbackPayload::itemName,
                FeedbackPayload::new);

        @Override
        public Type<FeedbackPayload> type() {
            return TYPE;
        }
    }

    /** What the server's file says, which the settings screen shows. {@link SettingsPayload} has what is in use. */
    public record SavedSettingsPayload(String json) implements CustomPacketPayload {
        public static final Type<SavedSettingsPayload> TYPE = new Type<>(Temper.id("saved_settings"));
        static final StreamCodec<RegistryFriendlyByteBuf, SavedSettingsPayload> CODEC =
                ByteBufCodecs.stringUtf8(MAX_JSON_LENGTH).<RegistryFriendlyByteBuf>cast().map(SavedSettingsPayload::new, SavedSettingsPayload::json);

        @Override
        public Type<SavedSettingsPayload> type() {
            return TYPE;
        }
    }

    /** Whether the player may change the server's settings. Sent whenever the game sends which commands they may use. */
    public record SettingsAccessPayload(boolean mayChange) implements CustomPacketPayload {
        public static final Type<SettingsAccessPayload> TYPE = new Type<>(Temper.id("settings_access"));
        static final StreamCodec<RegistryFriendlyByteBuf, SettingsAccessPayload> CODEC =
                ByteBufCodecs.BOOL.<RegistryFriendlyByteBuf>cast().map(SettingsAccessPayload::new, SettingsAccessPayload::mayChange);

        @Override
        public Type<SettingsAccessPayload> type() {
            return TYPE;
        }
    }

    /** Settings that somebody changed on their screen, and only those. The server asks whether they may. */
    public record ChangeSettingsPayload(String json) implements CustomPacketPayload {
        public static final Type<ChangeSettingsPayload> TYPE = new Type<>(Temper.id("change_settings"));
        static final StreamCodec<RegistryFriendlyByteBuf, ChangeSettingsPayload> CODEC =
                ByteBufCodecs.stringUtf8(MAX_JSON_LENGTH).<RegistryFriendlyByteBuf>cast().map(ChangeSettingsPayload::new, ChangeSettingsPayload::json);

        @Override
        public Type<ChangeSettingsPayload> type() {
            return TYPE;
        }
    }

    private TemperNetworking() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(SettingsPayload.TYPE, SettingsPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(LevelUpPayload.TYPE, LevelUpPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(FeedbackPayload.TYPE, FeedbackPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SavedSettingsPayload.TYPE, SavedSettingsPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SettingsAccessPayload.TYPE, SettingsAccessPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().registerLarge(ChangeSettingsPayload.TYPE, ChangeSettingsPayload.CODEC, 4 * MAX_JSON_LENGTH);
        ServerPlayNetworking.registerGlobalReceiver(ChangeSettingsPayload.TYPE, (changes, context) -> changeSettings(context.player(), changes));
        PayloadTypeRegistry.serverboundPlay().register(ChooseEnchantmentPayload.TYPE, ChooseEnchantmentPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SwapEnchantmentPayload.TYPE, SwapEnchantmentPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SwapEnchantmentPayload.TYPE,
                (swap, context) -> EnchantmentSwaps.request(context.player(), swap.containerId(), swap.slot(), swap.enchantment()));
        PayloadTypeRegistry.serverboundPlay().register(SwitchOffEnchantmentPayload.TYPE, SwitchOffEnchantmentPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SwitchOffEnchantmentPayload.TYPE,
                (off, context) -> EnchantmentSwaps.requestOff(context.player(), off.containerId(), off.slot(), off.enchantment()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            sendSettings(handler.player);
            sendAccess(handler.player);
        });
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
        if (ServerPlayNetworking.canSend(player, SavedSettingsPayload.TYPE)) {
            ServerPlayNetworking.send(player, new SavedSettingsPayload(GSON.toJson(TemperConfig.saved().writeInto(new JsonObject()))));
        }
    }

    public static void sendAccess(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, SettingsAccessPayload.TYPE)) {
            ServerPlayNetworking.send(player, new SettingsAccessPayload(SettingChanges.mayChange(player)));
        }
    }

    public static void changeSettings(ServerPlayer player, ChangeSettingsPayload changes) {
        if (!SettingChanges.mayChange(player)) {
            player.sendSystemMessage(Component.translatable("temper.settings.not_allowed").withStyle(ChatFormatting.RED));
            return;
        }
        try {
            SettingChanges.apply(player.createCommandSourceStack(), TemperConfig.parse(changes.json()));
        } catch (JsonParseException problem) {
            player.sendSystemMessage(Component.translatable("commands.temper.set.invalid", problem.getMessage()).withStyle(ChatFormatting.RED));
        }
    }

    public static void sendFeedback(ServerPlayer player, Feedback feedback, ItemStack item) {
        if (ServerPlayNetworking.canSend(player, FeedbackPayload.TYPE)) {
            ServerPlayNetworking.send(player, new FeedbackPayload(feedback, item.getHoverName()));
        }
    }

    public static void sendLevelUp(ServerPlayer player, ItemProgress.LevelUp levelUp, ItemStack stack) {
        if (ServerPlayNetworking.canSend(player, LevelUpPayload.TYPE)) {
            ServerPlayNetworking.send(player, new LevelUpPayload(levelUp.enchantment(), levelUp.level(), stack.getHoverName(),
                    EnchantmentNames.full(stack, levelUp.enchantment(), levelUp.level())));
        }
    }
}
