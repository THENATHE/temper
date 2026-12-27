package com.thenathe.temper.client.wheel;

import java.util.List;

/**
 * Where the cells of a strip go. One that is wider than the screen slides along so that the selected cell stays in view.
 *
 * @param lefts where each cell starts on the screen, which can be outside of it
 */
record StripLayout(int[] lefts, int totalWidth, boolean moreLeft, boolean moreRight) {
    static final int GAP = 1;

    /** @param selected the cell to keep in view, or -1 */
    static StripLayout of(List<Integer> widths, int selected, int screenWidth, int margin) {
        int[] lefts = new int[widths.size()];
        int total = 0;
        for (int i = 0; i < lefts.length; i++) {
            lefts[i] = total;
            total += widths.get(i) + GAP;
        }
        total = Math.max(0, total - GAP);
        int room = screenWidth - 2 * margin;
        int start = (screenWidth - total) / 2;
        if (total > room) {
            int middle = selected < 0 ? 0 : lefts[selected] + widths.get(selected) / 2;
            int scrolled = Math.clamp(middle - room / 2, 0, total - room);
            start = margin - scrolled;
        }
        for (int i = 0; i < lefts.length; i++) {
            lefts[i] += start;
        }
        return new StripLayout(lefts, total, start < margin, start + total > screenWidth - margin);
    }

    /** The selection after one turn of the scroll wheel. Between the last cell and the first there is a stop with nothing selected. */
    static int step(int selected, int direction, int count) {
        return Math.floorMod(selected + 1 + direction, count + 1) - 1;
    }
}
