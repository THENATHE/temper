package com.thenathe.temper.client;

import com.thenathe.temper.network.TemperNetworking.LevelUpPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The message above the hotbar when something levels up or is ready for an upgrade. News in quick succession share one message. */
final class LevelUpNotice {
    /** As long as the game shows such a message. */
    private static final int TICKS_TO_JOIN = 60;
    private static final int MOST_AT_ONCE = 4;
    private static final int MARGIN = 4;

    private static final List<Component> RECENT = new ArrayList<>();
    private static long lastTick;

    private LevelUpNotice() {
    }

    static void show(Minecraft minecraft, LevelUpPayload levelUp) {
        add(minecraft, Component.translatable("temper.level_up", levelUp.itemName(), levelUp.enchantmentName()));
    }

    static void add(Minecraft minecraft, Component news) {
        if (minecraft.level == null || !ClientSettings.get().levelUpNotice) {
            return;
        }
        long now = minecraft.level.getGameTime();
        if (now - lastTick > TICKS_TO_JOIN || now < lastTick) {
            RECENT.clear();
        }
        lastTick = now;
        RECENT.add(news);
        int room = minecraft.getWindow().getGuiScaledWidth() - 2 * MARGIN;
        while (RECENT.size() > MOST_AT_ONCE || RECENT.size() > 1 && minecraft.font.width(joined()) > room) {
            RECENT.removeFirst();
        }
        minecraft.gui.hud.setOverlayMessage(joined(), false);
    }

    private static Component joined() {
        MutableComponent message = Component.empty().withStyle(ChatFormatting.LIGHT_PURPLE);
        for (int i = 0; i < RECENT.size(); i++) {
            message.append(i == 0 ? "" : ", ").append(RECENT.get(i));
        }
        return message;
    }

    static void clear() {
        RECENT.clear();
    }
}
