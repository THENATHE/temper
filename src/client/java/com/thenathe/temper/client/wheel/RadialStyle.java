package com.thenathe.temper.client.wheel;

/** Colours and proportions of the Hotkey Wheel radial. Colours are ARGB. */
final class RadialStyle {
    static final int GOLD = 0xFFF1C56C;
    static final int TEXT = 0xFFE6E8EA;
    static final int DIM = 0xFF8A9199;

    static final int SCREEN_DIM = 0x66000000;
    /** Inventories are light, and the names around the ring have to be readable on them. */
    static final int INVENTORY_DIM = 0xA8000000;
    static final int TEXT_BAND = 0x99000000;
    static final int SECTOR = 0xDC263038;
    static final int SECTOR_HOVERED = 0xEE53616C;
    /** Behind what can't be on together with the option under the cursor. */
    static final int RIVAL = 0xEE8C2626;

    static final int MIN_RADIUS = 36;
    static final int MAX_RADIUS = 110;
    /** The smallest radius the layout shrinks to on very short screens. */
    static final int MIN_SHRUNK_RADIUS = 30;
    static final double INNER_RADIUS_RATIO = 0.42;
    static final double MARK_RADIUS_RATIO = 0.73;

    /** How far the sector under the cursor moves out. The names around the ring leave it no more room than this. */
    static final int HOVER_OFFSET = 3;
    /** How far beyond the drawn rim the cursor still selects before it counts as outside. */
    static final int OUTSIDE_MARGIN = 16;

    /** The text block under the radial, measured from the rim: the name, what choosing it does and its description or the hint. */
    static final int NAME_OFFSET = 18;
    static final int EFFECT_OFFSET = 31;
    static final int HINT_OFFSET = 44;
    static final int LINE_HEIGHT = 10;
    static final int TITLE_ABOVE = 24;
    /** The hearts and hotbar take the bottom 39 pixels. The text keeps 2 more clear of them. */
    static final int HUD_HEIGHT = 41;

    private RadialStyle() {
    }
}
