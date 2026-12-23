package com.thenathe.temper.trident;

/** A thrown trident that knows which inventory slot it left. */
public interface ReturnsToSlot {
    void temper$setSlot(int slot);
}
