package com.thenathe.temper.client;

import com.thenathe.temper.network.TemperNetworking.LevelUpPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.enchantment.Enchantment;

/** The message above the hotbar when something levels up. Level-ups in quick succession share one message. */
final class LevelUpNotice {
    /** As long as the game shows such a message. */
    private static final int TICKS_TO_JOIN = 60;
    private static final int MOST_AT_ONCE = 4;

    private static final List<Component> RECENT = new ArrayList<>();
    private static long lastTick;

    private LevelUpNotice() {
    }

    static void show(Minecraft minecraft, LevelUpPayload levelUp) {
        if (minecraft.level == null || !ClientSettings.get().levelUpNotice) {
            return;
        }
        long now = minecraft.level.getGameTime();
        if (now - lastTick > TICKS_TO_JOIN || now < lastTick) {
            RECENT.clear();
        }
        lastTick = now;
        Component enchantment = Enchantment.getFullname(levelUp.enchantment(), levelUp.level());
        RECENT.add(Component.translatable("temper.level_up", levelUp.itemName(), enchantment));
        while (RECENT.size() > MOST_AT_ONCE) {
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
