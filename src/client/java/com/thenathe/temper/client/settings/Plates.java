package com.thenathe.temper.client.settings;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The button surface in both looks, shared by buttons, dropdowns and the reset button. */
public final class Plates {
    private Plates() {
    }

    /**
     * @param chosen a pressed-in state: a chosen segment or the open tab
     */
    public static void draw(GuiGraphicsExtractor graphics, Look look, int x, int y, int w, int h,
                            boolean active, boolean hot, boolean chosen) {
        if (!look.isHouse()) {
            VanillaFrame.sprite(graphics, VanillaFrame.button(active && !chosen, hot), x, y, w, h);
            return;
        }
        HouseColors house = look.house();
        if (chosen) {
            Bevels.raised(graphics, x, y, w, h, !active ? Palette.shade(house.accent(), -0.4F) : hot ? house.accentHot() : house.accent());
        } else if (!active) {
            Bevels.sunken(graphics, house, x, y, w, h);
        } else if (hot) {
            Bevels.raised(graphics, x, y, w, h, house.accent());
        } else {
            Bevels.raised(graphics, house, x, y, w, h);
        }
    }
}
