package com.thenathe.temper.client.wheel;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds places around a ring for the names of its slots. The first name goes above the ring and one straight across
 * from it below; the others go down both sides, where they are kept from running into each other.
 */
final class WheelLabels {
    /** Between the middle of the names above and below and the rim. */
    private static final int ABOVE_AND_BELOW = 8;
    private static final int GAP = 6;
    private static final int LINE_HEIGHT = 10;
    private static final int HALF_LINE = LINE_HEIGHT / 2;

    enum Side { LEFT, MIDDLE, RIGHT }

    /** Where a name starts, ends or has its middle, depending on the side. Relative to the centre, with y in the middle of the line. */
    record Label(Side side, int x, int y) {
    }

    private WheelLabels() {
    }

    static List<Label> place(int radius, int count) {
        Label[] labels = new Label[count];
        List<Integer> right = new ArrayList<>();
        List<Integer> left = new ArrayList<>();
        for (int slot = 0; slot < count; slot++) {
            if (slot == 0) {
                labels[slot] = new Label(Side.MIDDLE, 0, -radius - ABOVE_AND_BELOW);
            } else if (slot * 2 == count) {
                labels[slot] = new Label(Side.MIDDLE, 0, radius + ABOVE_AND_BELOW);
            } else if (slot * 2 < count) {
                right.add(slot);
            } else {
                left.addFirst(slot);
            }
        }
        placeSide(labels, right, Side.RIGHT, radius, count);
        placeSide(labels, left, Side.LEFT, radius, count);
        return List.of(labels);
    }

    /** @param slots from top to bottom */
    private static void placeSide(Label[] labels, List<Integer> slots, Side side, int radius, int count) {
        if (slots.isEmpty()) {
            return;
        }
        int limit = radius - 2;
        int spacing = slots.size() == 1 ? 0 : Math.min(LINE_HEIGHT, 2 * limit / (slots.size() - 1));
        int[] heights = new int[slots.size()];
        for (int i = 0; i < heights.length; i++) {
            int wanted = (int) Math.round(Math.sin(RadialGeometry.angle(slots.get(i), count)) * (radius + GAP));
            int highest = i == 0 ? -limit : heights[i - 1] + spacing;
            heights[i] = Math.clamp(wanted, highest, Math.max(highest, limit));
        }
        for (int i = heights.length - 1; i >= 0; i--) {
            int lowest = i == heights.length - 1 ? limit : heights[i + 1] - spacing;
            heights[i] = Math.min(heights[i], lowest);
            int distance = besideRing(radius + GAP, heights[i]);
            labels[slots.get(i)] = new Label(side, side == Side.RIGHT ? distance : -distance, heights[i]);
        }
    }

    /** How far from the middle a line of text at this height has to start to stay outside the circle. */
    private static int besideRing(int radius, int y) {
        int nearest = Math.max(0, Math.abs(y) - HALF_LINE);
        return (int) Math.ceil(Math.sqrt(Math.max(0, radius * radius - nearest * nearest)));
    }
}
