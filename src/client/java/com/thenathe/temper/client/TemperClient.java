package com.thenathe.temper.client;

import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.network.TemperNetworking.FeedbackPayload;
import com.thenathe.temper.network.TemperNetworking.LevelUpPayload;
import com.thenathe.temper.network.TemperNetworking.SavedSettingsPayload;
import com.thenathe.temper.network.TemperNetworking.SettingsAccessPayload;
import com.thenathe.temper.network.TemperNetworking.SettingsPayload;
import com.thenathe.temper.pinnacle.RainbowNames;
import com.thenathe.temper.table.TemperTableMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.WritableRegistry;

public final class TemperClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TemperKeys.register();
        RainbowNames.useOnClient(() -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            return connection == null ? null : connection.registryAccess();
        });
        MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN,
                TemperTableMenu.TYPE, TemperTableScreen::new);
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> ItemTooltips.add(stack, context, lines));
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> ElytraTooltip.add(stack, context.registries(), lines));

        ClientPlayNetworking.registerGlobalReceiver(SettingsPayload.TYPE, (payload, context) -> {
            // In single-player this is the server's own copy, which it already uses.
            if (!context.client().hasSingleplayerServer()) {
                TemperConfig.useFromServer(payload.values());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(LevelUpPayload.TYPE, (payload, context) -> {
            LevelUpNotice.show(context.client(), payload);
            ItemFeedback.levelUp(context.client());
        });
        ClientPlayNetworking.registerGlobalReceiver(FeedbackPayload.TYPE, (payload, context) -> ItemFeedback.receive(context.client(), payload));
        ClientPlayNetworking.registerGlobalReceiver(SavedSettingsPayload.TYPE, (payload, context) -> ServerSettings.receive(payload));
        ClientPlayNetworking.registerGlobalReceiver(SettingsAccessPayload.TYPE, (payload, context) -> ServerSettings.receiveAccess(payload.mayChange()));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
            TemperConfig.useFromServer(null);
            ServerSettings.forget();
            LevelUpNotice.clear();
        });
    }
}
