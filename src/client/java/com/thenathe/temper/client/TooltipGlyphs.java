package com.thenathe.temper.client;

import com.thenathe.temper.Temper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Pictures drawn as text, so they fit into any tooltip: progress bars and the pinnacle icons. See {@code font/tooltip.json}. */
final class TooltipGlyphs {
    static final String SWORD = "\uE010";
    static final String PICKAXE = "\uE011";
    static final String CHESTPLATE = "\uE012";

    private static final FontDescription FONT = new FontDescription.Resource(Temper.id("tooltip"));
    private static final int FILLED_COLOR = 0xC98BFF;
    private static final int EMPTY_COLOR = 0x3F3F3F;
    /** The bar pieces are 1, 2, 4 and so on up to 64 pixels wide, with the narrowest at this character. */
    private static final char NARROWEST_PIECE = '\uE000';
    private static final int WIDEST_PIECE_BITS = 6;
    /** Takes back the pixel the game leaves after every glyph. */
    private static final char BACK_ONE_PIXEL = '\uE00F';

    private TooltipGlyphs() {
    }

    static MutableComponent icon(String icon) {
        return Component.literal(icon).withStyle(style(0xFFFFFF));
    }

    static Component bar(int width, float progress) {
        int filled = Math.clamp(Math.round(width * progress), 0, width);
        return Component.empty()
                .append(Component.literal(pieces(filled)).withStyle(style(FILLED_COLOR)))
                .append(Component.literal(pieces(width - filled)).withStyle(style(EMPTY_COLOR)));
    }

    private static Style style(int color) {
        return Style.EMPTY.withFont(FONT).withColor(color).withShadowColor(0).withItalic(false);
    }

    /** Text that draws as a solid strip exactly {@code width} pixels wide. */
    static String pieces(int width) {
        StringBuilder text = new StringBuilder();
        for (int bits = WIDEST_PIECE_BITS; bits >= 0; bits--) {
            while (width >= 1 << bits) {
                text.append((char) (NARROWEST_PIECE + bits)).append(BACK_ONE_PIXEL);
                width -= 1 << bits;
            }
        }
        return text.toString();
    }
}
