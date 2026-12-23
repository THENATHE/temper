package com.thenathe.temper.client;

import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.network.TemperNetworking.LevelUpPayload;
import com.thenathe.temper.network.TemperNetworking.SettingsPayload;
import com.thenathe.temper.table.TemperTableMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

public final class TemperClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TemperKeys.register();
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
        ClientPlayNetworking.registerGlobalReceiver(LevelUpPayload.TYPE, (payload, context) -> LevelUpNotice.show(context.client(), payload));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
            TemperConfig.useFromServer(null);
            LevelUpNotice.clear();
        });
    }
}
