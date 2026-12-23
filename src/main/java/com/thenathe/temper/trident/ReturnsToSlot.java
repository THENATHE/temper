package com.thenathe.temper.trident;

import net.minecraft.world.entity.player.Player;

/** A thrown trident that knows which inventory slot it left. */
public interface ReturnsToSlot {
    void temper$setSlot(int slot);

    /** Whether it is on its way back to this player, and the slot it left is free and it may go there. */
    boolean temper$fitsItsSlot(Player player);
}
