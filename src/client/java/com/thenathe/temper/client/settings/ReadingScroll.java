package com.thenathe.temper.client.settings;

/** Moves text that is taller than its box slowly enough to be read, down to its end and then back to the start. */
final class ReadingScroll {
    private static final int REST_MILLIS = 2500;
    private static final int MILLIS_PER_PIXEL = 160;

    private ReadingScroll() {
    }

    /**
     * @param elapsed  milliseconds since the text appeared
     * @param overflow how many pixels of it don't fit
     */
    static int offset(long elapsed, int overflow) {
        if (overflow <= 0) {
            return 0;
        }
        long travel = (long) overflow * MILLIS_PER_PIXEL;
        long moment = elapsed % (travel + 2 * REST_MILLIS) - REST_MILLIS;
        return (int) (Math.clamp(moment, 0, travel) / MILLIS_PER_PIXEL);
    }
}
