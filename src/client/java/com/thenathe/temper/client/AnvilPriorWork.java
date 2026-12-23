package com.thenathe.temper.client;

import com.thenathe.temper.repair.PriorWork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AnvilMenu;

/** Says in the anvil's screen how much of the price is there because of earlier anvil work. */
public final class AnvilPriorWork {
    private static final int COLOR = 0xFFFFC94D;
    private static final int BACKDROP_COLOR = 0x4F000000;
    /** Between the name and the slots, ending where the price ends. */
    private static final int RIGHT = 168;
    private static final int TOP = 36;
    private static final int HEIGHT = 10;

    private AnvilPriorWork() {
    }

    public static void draw(AnvilMenu menu, GuiGraphicsExtractor graphics) {
        int levels = ((PriorWork) menu).temper$priorWork();
        boolean hasPrice = menu.getCost() > 0 && (menu.getSlot(AnvilMenu.RESULT_SLOT).hasItem() || menu.getCost() >= 40);
        if (levels == 0 || !hasPrice || !ClientSettings.get().showPriorWork) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        Component text = Component.translatable("temper.anvil.prior_work", levels);
        int left = RIGHT - 2 - font.width(text);
        graphics.fill(left - 2, TOP, RIGHT, TOP + HEIGHT, BACKDROP_COLOR);
        graphics.text(font, text, left, TOP + 1, COLOR);
    }
}
