package com.thenathe.temper.station;

import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What Temper does in a grindstone with an item and something else, in either order. None of it gives experience.
 *
 * @param itemSlot the slot of the item that is worked on; the other one holds what is used up for it
 */
public record GrindstoneJob(Kind kind, int itemSlot) {
    public enum Kind { LIFT_CURSES, CLEAR_COST }

    /** The job for what lies in the grindstone, whatever the settings say. No other use of a grindstone has these in it. */
    public static Optional<GrindstoneJob> find(ItemStack top, ItemStack bottom, HolderLookup.Provider registries) {
        return find(top, bottom, 0, registries).or(() -> find(bottom, top, 1, registries));
    }

    private static Optional<GrindstoneJob> find(ItemStack item, ItemStack other, int itemSlot, HolderLookup.Provider registries) {
        if (CurseCleanser.applies(item, other, registries)) {
            return Optional.of(new GrindstoneJob(Kind.LIFT_CURSES, itemSlot));
        }
        return ScrapReset.applies(item, other) ? Optional.of(new GrindstoneJob(Kind.CLEAR_COST, itemSlot)) : Optional.empty();
    }

    public boolean isOn() {
        return switch (kind) {
            case LIFT_CURSES -> CurseCleanser.isOn();
            case CLEAR_COST -> ScrapReset.isOn();
        };
    }

    public ItemStack result(ItemStack top, ItemStack bottom, HolderLookup.Provider registries) {
        ItemStack item = itemSlot == 0 ? top : bottom;
        return switch (kind) {
            case LIFT_CURSES -> CurseCleanser.cleanse(item, registries);
            case CLEAR_COST -> ScrapReset.clear(item);
        };
    }

    void payFor(Container inputs, Player player) {
        int otherSlot = 1 - itemSlot;
        switch (kind) {
            case LIFT_CURSES -> CurseCleanser.payFor(inputs, itemSlot, otherSlot, player);
            case CLEAR_COST -> {
                inputs.removeItem(itemSlot, 1);
                inputs.removeItem(otherSlot, 1);
            }
        }
    }

    /** Whether a grindstone takes this only because of Temper. */
    static boolean usesUp(ItemStack stack) {
        return CurseCleanser.isOn() && CurseCleanser.isShard(stack) || ScrapReset.isOn() && ScrapReset.isScrap(stack);
    }
}
