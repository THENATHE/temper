package com.thenathe.temper.durability;

import com.thenathe.temper.compat.SwiftFlight;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.enchantment.CustomEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** Enchantments that are switched off: nothing gives them, and on items that have them they do nothing. */
public final class DisabledEnchantments {
    private DisabledEnchantments() {
    }

    public static boolean isDisabled(Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.MENDING) && TemperConfig.get(Settings.MENDING) == MendingMode.OFF
                || CustomEnchantments.isSwitchedOff(enchantment) || SwiftFlight.isReplaced(enchantment);
    }
}
