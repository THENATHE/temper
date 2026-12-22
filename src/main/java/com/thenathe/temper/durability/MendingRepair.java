package com.thenathe.temper.durability;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.apache.commons.lang3.mutable.MutableFloat;

/** What Mending repairs with experience, and what it takes to grow. */
public final class MendingRepair {
    private MendingRepair() {
    }

    /** The level of Mending on an item, even a broken one; 0 without it. */
    public static int levelOn(ItemStack stack) {
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            if (entry.getKey().is(Enchantments.MENDING)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    public static boolean drawsExperience(int level) {
        return TemperConfig.get(Settings.MENDING).experienceShare(level) > 0;
    }

    /** @param asInVanilla the durability this much experience would restore in vanilla, which is wrong for broken items */
    public static int durabilityFor(ServerLevel level, ItemStack stack, int experience, int asInVanilla) {
        int full = BrokenItems.isBroken(stack) ? forBrokenItem(level, stack, experience) : asInVanilla;
        float share = TemperConfig.get(Settings.MENDING).experienceShare(levelOn(stack));
        return share > 0 && share < 1 ? partOf(full, share, level.getRandom().nextFloat()) : full;
    }

    /** The enchantments of a broken item do nothing, except that Mending may bring it back. */
    private static int forBrokenItem(ServerLevel level, ItemStack stack, int experience) {
        MutableFloat durability = new MutableFloat(experience);
        stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()
                .forEach(entry -> entry.getKey().value().modifyDurabilityToRepairFromXp(level, entry.getIntValue(), stack, durability));
        return Math.max(0, durability.intValue());
    }

    /**
     * A share of some durability in whole points. What is left over becomes one more point with matching odds, so many
     * small orbs repair as much as one large one.
     *
     * @param roll a random number from 0 up to, but not including, 1
     */
    static int partOf(int durability, float share, float roll) {
        return (int) (durability * share + roll);
    }

    /** The durability that has to be restored before Mending reaches II. */
    public static int pointsToGrow(int maxDurability, double fullRepairs) {
        return (int) Math.clamp(Math.ceil(maxDurability * fullRepairs), 1, Integer.MAX_VALUE);
    }
}
