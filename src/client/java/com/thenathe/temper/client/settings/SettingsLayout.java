package com.thenathe.temper.client.settings;

/**
 * Screen geometry, worked out on every resize: a centred block at most 640 wide with a navigation
 * column of about three tenths and the panel 24 from the top, under them a description bar across
 * the whole screen, and the footer 26 from the bottom.
 */
public record SettingsLayout(
        int contentX, int contentW,
        int navX, int navW, int navTop, int navStep, int navH, int navVisible, boolean sideTabs,
        int panelX, int panelY, int panelW, int panelH,
        int listX, int listY, int listW, int listBottom,
        int describeX, int describeY, int describeW, int describeH, int describeTextX, int describeTextW,
        int footerY) {

    public static final int TITLE_Y = 8;
    public static final int PANEL_Y = 24;
    public static final int FOOTER_FROM_BOTTOM = 26;
    public static final int ROW_H = 24;
    public static final int SEARCH_H = 18;
    private static final int SCROLLBAR_ROOM = 18;
    /** Above and below the text in the description bar. */
    public static final int DESCRIBE_PAD_Y = 6;
    private static final int DESCRIBE_MARGIN = 10;
    private static final int DESCRIBE_GAP = 4;
    /** Lines in the description bar that are always there: the setting's name and one of text. */
    private static final int LEAST_DESCRIBE_LINES = 2;
    /** However long the descriptions are, three and a half rows of the list stay in view. */
    private static final int LEAST_LIST_H = 84;
    private static final int LEAST_NAV_STEP = 12;

    /** The room for text in the description bar, which has to be known to count its lines. */
    public static int describeTextW(int width, boolean house) {
        return contentW(width) - 2 * describePad(house);
    }

    private static int describePad(boolean house) {
        return house ? 6 : 9;
    }

    private static int contentW(int width) {
        return Math.min(640, width - 20);
    }

    /**
     * @param scrollRoom whether the vanilla look's scrollbar needs room beside the list. The
     *                   house look's thin bar sits in the panel padding and needs none.
     * @param describeLines how many lines the longest description takes, with the setting's name
     */
    public static SettingsLayout of(int width, int height, boolean house, int tabs, boolean scrollRoom, int describeLines) {
        int contentW = contentW(width);
        int contentX = (width - contentW) / 2;
        int navW = Math.clamp(contentW * 3 / 10, 90, 180);
        int panelX = contentX + navW + 6;
        int panelW = contentW - navW - 6;
        int footerY = height - FOOTER_FROM_BOTTOM;
        int listInset = house ? 6 : 9;
        int listFoot = house ? 4 : 8;

        // The bar takes what the longest description needs, but never the last rows of the list.
        int describePad = describePad(house);
        int describeBottom = footerY - 6;
        int mostForBar = describeBottom - DESCRIBE_GAP - PANEL_Y - listInset - listFoot - LEAST_LIST_H;
        int describeH = Math.max(describeH(LEAST_DESCRIBE_LINES), Math.min(describeH(describeLines), mostForBar));
        int describeY = describeBottom - describeH;
        int panelH = Math.max(40, describeY - DESCRIBE_GAP - PANEL_Y);
        int navTop = PANEL_Y + 24;

        // Vanilla side tabs need 28 px each; when they don't fit, both looks use plain buttons.
        int navRoom = panelH - 24;
        boolean sideTabs = !house && tabs * 28 <= navRoom;
        int navStep = sideTabs ? 28 : Math.clamp(navRoom / Math.max(1, tabs), LEAST_NAV_STEP, 22);
        int navH = sideTabs ? 27 : Math.min(20, navStep - 1);
        int navVisible = Math.clamp(navRoom / navStep, 1, tabs);

        int listX = panelX + (house ? 10 : 12);
        int listY = PANEL_Y + listInset;
        int listW = panelW - (house ? 20 : 24 + (scrollRoom ? SCROLLBAR_ROOM : 0));
        int listBottom = PANEL_Y + panelH - listFoot;

        return new SettingsLayout(contentX, contentW, contentX, navW, navTop, navStep, navH, navVisible, sideTabs,
                panelX, PANEL_Y, panelW, panelH, listX, listY, listW, listBottom,
                DESCRIBE_MARGIN, describeY, width - 2 * DESCRIBE_MARGIN, describeH, contentX + describePad, contentW - 2 * describePad, footerY);
    }

    private static int describeH(int lines) {
        return 2 * DESCRIBE_PAD_Y + 10 * lines;
    }

    public boolean navScrolls(int tabs) {
        return navVisible < tabs;
    }

    /** @param tab counted from the first one in view */
    public int navY(int tab) {
        return navTop + tab * navStep;
    }

    public int listH() {
        return listBottom - listY;
    }

    public int controlW() {
        return Math.clamp(listW * 2 / 5, 80, 150);
    }

    /** Numbers are short, so their fields leave more room for the label. */
    public int numberW() {
        return Math.min(controlW(), 70);
    }

    /** Offsets from listX: the reset button is flush right, the control column just before it. */
    public int resetDx() {
        return listW - ResetButton.SIZE;
    }

    public int controlDx() {
        return resetDx() - 4 - controlW();
    }

    public int vanillaScrollbarX() {
        return panelX + panelW - 8 - VanillaFrame.SCROLLBAR_W;
    }
}
