package com.thenathe.temper.pinnacle.behaviour;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.swapping.RestingEnchantments;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;

/** Auto-Smelt II: a share of what Fortune would have added, if the tool has Fortune above its maximum as well. */
public final class AutoSmeltPinnacle {
    private AutoSmeltPinnacle() {
    }

    /**
     * The level of the Fortune that the drops get a share of, or 0 for none. It is out of action beside Auto-Smelt, so it
     * counts for being on the tool.
     *
     * @param working the level Fortune works at by itself, which leaves nothing to add
     */
    public static int fortuneLevel(Holder<Enchantment> enchantment, int working, @Nullable ItemInstance tool) {
        if (working > 0 || !enchantment.is(Enchantments.FORTUNE) || !(tool instanceof ItemStack stack)
                || CustomEnchantments.level(stack, CustomEnchantments.AUTO_SMELT) == 0
                || !BehaviourPinnacles.has(stack, CustomEnchantments.AUTO_SMELT.key())) {
            return 0;
        }
        int level = Math.max(RestingEnchantments.on(stack).of(Enchantments.FORTUNE), EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment));
        return level > enchantment.value().getMaxLevel() ? level : 0;
    }

    /**
     * How many of a drop there are.
     *
     * @param countAt gives the number for a level of Fortune and a seed. The same seed for both levels makes the same luck
     *         of them, so that the difference is what Fortune adds and nothing else.
     */
    public static int count(IntBinaryOperator countAt, int fortune, int seed, float roll) {
        int without = countAt.applyAsInt(0, seed);
        return without + share(countAt.applyAsInt(fortune, seed) - without, TemperConfig.get(Settings.AUTO_SMELT_FORTUNE_PERCENT), roll);
    }

    /**
     * What is left over of a whole item becomes one more with matching odds.
     *
     * @param roll a random number from 0 up to, but not including, 1
     */
    static int share(int extra, int percent, float roll) {
        return extra <= 0 ? 0 : (int) (extra * (long) percent / 100.0 + roll);
    }

    /** For drops that come or don't: whether this one gets Fortune's chance, which comes to the same share of what it adds. */
    public static boolean getsChance(float roll) {
        return roll * 100 < TemperConfig.get(Settings.AUTO_SMELT_FORTUNE_PERCENT);
    }
}
