package com.thenathe.temper.curse;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.table.TableChoices;
import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/** Buying a curse of one's choice at an enchanting table, by itself and with nothing made cheaper. */
public final class CursePurchase {
    private CursePurchase() {
    }

    /**
     * Whether the table sells this curse without its book in a shelf nearby. Books are left out, as in a bargain: a curse
     * only goes onto one if it has been found.
     */
    public static boolean sells(ItemStack item, Holder<Enchantment> enchantment) {
        return enchantment.is(EnchantmentTags.CURSE) && Curses.areBargains() && TemperConfig.get(Settings.CURSE_PURCHASE)
                && !TableChoices.isBook(item);
    }

    public static int levels() {
        return TemperConfig.get(Settings.CURSE_PRICE_LEVELS);
    }
}
