package com.thenathe.temper.enchantment;

import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.enchantment.Enchantment;

/** The level at which the game applies an enchantment's effects. The item, its tooltip and the pinnacle rules keep the level it has. */
public final class EffectiveLevels {
    private EffectiveLevels() {
    }

    /** 0 for one that is switched off or has no business on this item, and no more than the maximum where the level above it is a behaviour. */
    public static int of(Holder<Enchantment> enchantment, ItemInstance item, int level) {
        if (CustomEnchantments.isSwitchedOff(enchantment) || WiderEnchantments.freezesTheWearersWater(item, enchantment)) {
            return 0;
        }
        int maximum = enchantment.value().getMaxLevel();
        return level > maximum && BehaviourPinnacles.replacesLevel(enchantment, item) ? maximum : level;
    }
}
