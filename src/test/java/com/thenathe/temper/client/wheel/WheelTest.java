package com.thenathe.temper.client.wheel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenathe.temper.client.wheel.WheelLabels.Label;
import com.thenathe.temper.client.wheel.WheelLabels.Side;
import java.util.List;
import org.junit.jupiter.api.Test;

class WheelTest {
    @Test
    void everySlotIsChosenByPointingAtIt() {
        for (int count = 1; count <= 24; count++) {
            for (int slot = 0; slot < count; slot++) {
                double angle = RadialGeometry.angle(slot, count);
                assertEquals(slot, RadialGeometry.selection(Math.cos(angle) * 40, Math.sin(angle) * 40, 20, 60, count));
            }
        }
        assertEquals(-1, RadialGeometry.selection(3, 3, 20, 60, 4));
        assertEquals(-1, RadialGeometry.selection(70, 0, 20, 60, 4));
    }

    @Test
    void namesStayOutsideTheRingAndApart() {
        for (int radius : new int[] {45, 61, 110}) {
            for (int count = 1; count <= 2 * (radius / 6); count++) {
                List<Label> labels = WheelLabels.place(radius, count);
                assertEquals(count, labels.size());
                for (Label label : labels) {
                    int nearest = Math.max(0, Math.abs(label.y()) - 5);
                    assertTrue(Math.hypot(label.x(), nearest) >= radius, "inside the ring");
                }
                for (Side side : List.of(Side.LEFT, Side.RIGHT)) {
                    int[] heights = labels.stream().filter(label -> label.side() == side).mapToInt(Label::y).sorted().toArray();
                    for (int i = 1; i < heights.length; i++) {
                        assertTrue(heights[i] - heights[i - 1] >= Math.min(10, 2 * (radius - 2) / (heights.length - 1)), count + " names");
                    }
                }
            }
        }
    }

    @Test
    void aLongDescriptionEndsAboveTheHearts() {
        for (int height : new int[] {240, 320, 540}) {
            for (int lines = 1; lines <= 6; lines++) {
                RadialGeometry.Layout layout = RadialGeometry.layout(320, height, lines);
                int textBottom = layout.centerY() + layout.radius() + RadialStyle.HINT_OFFSET + RadialStyle.LINE_HEIGHT * (lines - 1) + 9;
                assertTrue(textBottom <= height - RadialStyle.HUD_HEIGHT, lines + " lines on " + height);
                assertTrue(layout.centerY() - layout.radius() >= RadialStyle.TITLE_ABOVE, lines + " lines on " + height);
            }
        }
    }

    @Test
    void aWideStripKeepsTheSelectedCellInView() {
        List<Integer> widths = List.of(90, 60, 120, 80, 100, 70, 110, 90, 60, 100, 80);
        for (int selected = 0; selected < widths.size(); selected++) {
            StripLayout layout = StripLayout.of(widths, selected, 320, 16);
            int left = layout.lefts()[selected];
            assertTrue(left >= 16 && left + widths.get(selected) <= 304, "cell " + selected);
        }
        assertFalse(StripLayout.of(widths, 0, 320, 16).moreLeft());
        assertTrue(StripLayout.of(widths, 0, 320, 16).moreRight());
        assertFalse(StripLayout.of(widths, 10, 320, 16).moreRight());
        StripLayout narrow = StripLayout.of(List.of(50, 49), -1, 320, 16);
        assertEquals(110, narrow.lefts()[0]);
        assertFalse(narrow.moreLeft() || narrow.moreRight());
    }

    @Test
    void scrollingPassesAStopWithNothingSelected() {
        assertEquals(0, StripLayout.step(-1, 1, 3));
        assertEquals(2, StripLayout.step(-1, -1, 3));
        assertEquals(-1, StripLayout.step(2, 1, 3));
        assertEquals(-1, StripLayout.step(0, -1, 3));
    }
}
