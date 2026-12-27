package com.thenathe.temper.client.wheel;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
