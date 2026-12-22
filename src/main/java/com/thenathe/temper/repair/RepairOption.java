package com.thenathe.temper.repair;

import net.minecraft.core.HolderSet;
import net.minecraft.world.item.Item;

/** One kind of material that repairs an item, and how many of it make a full repair. */
public record RepairOption(HolderSet<Item> materials, int units) {
}
