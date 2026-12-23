package com.thenathe.temper.ranged;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Quick Charge on a bow, which takes the same share off the time to draw it as off loading a crossbow. */
public final class BowDraw {
    private static final float CROSSBOW_SECONDS = 1.25F;
    private static final float SHORTEST_SHARE = 0.05F;

    private BowDraw() {
    }

    /** How long the bow would have to be drawn without Quick Charge to get as far as it has in {@code ticks}. */
    public static int equivalentTicks(ItemStack bow, LivingEntity user, int ticks) {
        if (!TemperConfig.get(Settings.SHARED_RANGED_ENCHANTMENTS) || !bow.is(ItemTags.BOW_ENCHANTABLE)) {
            return ticks;
        }
        return scale(ticks, EnchantmentHelper.modifyCrossbowChargingTime(bow, user, CROSSBOW_SECONDS));
    }

    /** @param crossbowSeconds how long a crossbow with the same enchantments would take to load */
    static int scale(int ticks, float crossbowSeconds) {
        return Math.round(ticks / Math.max(SHORTEST_SHARE, crossbowSeconds / CROSSBOW_SECONDS));
    }
}
