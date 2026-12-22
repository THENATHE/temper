package com.thenathe.temper.loot;

/** Everything one kill or one block drops shares a single roll for Mending's perks. */
public interface PerkRoll {
    /** From 0 up to, but not including, 1. */
    float temper$perkRoll();
}
