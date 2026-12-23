package com.thenathe.temper.table;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * One row of the enchanting table's list. The server works out the same rows as the screen, so it can only be asked
 * for what the screen would offer.
 *
 * @param levels experience levels it costs
 * @param books books that must stand around the table
 * @param conflicts enchantments that exclude it; if it can be had anyway, it goes on at rest
 */
public record TableChoice(Holder<Enchantment> enchantment, int levels, int books, Status status, List<Holder<Enchantment>> conflicts) {
    public enum Status {
        READY,
        /** On the item already. */
        APPLIED,
        /** On the item already, at rest. */
        RESTING,
        CONFLICTING,
        NEEDS_PAYMENT,
        NEEDS_BOOKS,
        NEEDS_LEVELS,
        /** Above its maximum on the item it would come from. */
        RAISED,
        /** The other item is cursed. */
        CURSED_TARGET,
        /** Not known yet: its book has to stand in a chiseled bookshelf nearby. */
        LOCKED,
        /** The book beside the item has it too, and can be used up to bring it on. */
        FEEDS
    }

    public boolean isReady() {
        return status == Status.READY || status == Status.FEEDS;
    }
}
