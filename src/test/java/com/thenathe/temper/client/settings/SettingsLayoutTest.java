package com.thenathe.temper.client.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SettingsLayoutTest {
    private static final int TABS = 12;
    private static final int[][] WINDOWS = {{320, 240}, {427, 240}, {500, 320}, {640, 360}, {960, 540}};

    @Test
    void theBarIsAcrossTheScreenBetweenTheListAndTheFooter() {
        for (int[] window : WINDOWS) {
            for (boolean house : new boolean[] {true, false}) {
                for (int lines = 2; lines <= 9; lines++) {
                    SettingsLayout layout = SettingsLayout.of(window[0], window[1], house, TABS, false, lines);
                    assertEquals(window[0], 2 * layout.describeX() + layout.describeW());
                    assertTrue(layout.panelY() + layout.panelH() < layout.describeY());
                    assertTrue(layout.describeY() + layout.describeH() < layout.footerY());
                    assertTrue(layout.listH() >= 84, "room for the list with " + lines + " lines");
                    assertTrue(layout.navY(layout.navVisible() - 1) + layout.navH() <= layout.describeY());
                    assertTrue(layout.navVisible() >= 5 && layout.navVisible() <= TABS);
                }
            }
        }
    }

    @Test
    void theBarHoldsTheLongestDescriptionWhereThereIsRoom() {
        for (boolean house : new boolean[] {true, false}) {
            SettingsLayout layout = SettingsLayout.of(640, 360, house, TABS, false, 5);
            assertEquals(50, layout.describeH() - 2 * SettingsLayout.DESCRIBE_PAD_Y);
        }
    }

    @Test
    void longTextRestsAtBothEnds() {
        assertEquals(0, ReadingScroll.offset(100_000, 0));
        assertEquals(0, ReadingScroll.offset(2500, 20));
        assertEquals(10, ReadingScroll.offset(2500 + 1600, 20));
        assertEquals(20, ReadingScroll.offset(2500 + 3200 + 2499, 20));
        assertEquals(0, ReadingScroll.offset(2500 + 3200 + 2500, 20));
    }
}
