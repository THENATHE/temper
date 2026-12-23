package com.thenathe.temper.pinnacle.behaviour;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;

/** Density VI: a smash attack from low down counts as a longer fall. Whether it is a smash attack at all stays as it is. */
public final class DensityPinnacle {
    private DensityPinnacle() {
    }

    public static double fallDistance(@Nullable ItemStack mace, double fallen) {
        return mace != null && BehaviourPinnacles.has(mace, Enchantments.DENSITY)
                ? Math.max(fallen, TemperConfig.get(Settings.PINNACLE_DENSITY_FLOOR)) : fallen;
    }
}
