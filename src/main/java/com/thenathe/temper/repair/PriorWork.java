package com.thenathe.temper.repair;

/** Lets the anvil's screen ask its menu how much of the price comes from earlier anvil work. */
public interface PriorWork {
    /** In levels; 0 if there is none or the price doesn't depend on it. */
    int temper$priorWork();
}
