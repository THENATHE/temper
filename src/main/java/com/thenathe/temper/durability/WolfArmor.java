package com.thenathe.temper.durability;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Wolf armour that never wears counts as an item without durability, like horse armour. Wear it had before stays stored
 * on the item, unseen, and is back if the setting is switched off.
 */
public final class WolfArmor {
    private WolfArmor() {
    }

    public static boolean neverWears(ItemStack stack) {
        return stack.is(Items.WOLF_ARMOR) && TemperConfig.get(Settings.WOLF_ARMOR_NEVER_WEARS);
    }
}
