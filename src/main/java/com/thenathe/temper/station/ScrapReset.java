package com.thenathe.temper.station;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Netherite scrap clears what earlier anvil work added to an item's price. Carried over from Vanilla+ Features. */
public final class ScrapReset {
    private ScrapReset() {
    }

    public static boolean isOn() {
        return TemperConfig.get(Settings.SCRAP_CLEARS_COST);
    }

    static boolean isScrap(ItemStack stack) {
        return stack.is(Items.NETHERITE_SCRAP);
    }

    public static boolean applies(ItemStack item, ItemStack scrap) {
        return isScrap(scrap) && !isScrap(item) && item.getCount() == 1 && item.getOrDefault(DataComponents.REPAIR_COST, 0) > 0;
    }

    public static ItemStack clear(ItemStack item) {
        ItemStack result = item.copy();
        // Every item has this by default, so 0 leaves no trace, while removing it would be saved as a change of its own.
        result.set(DataComponents.REPAIR_COST, 0);
        return result;
    }
}
