package com.thenathe.temper.durability;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.curse.Curses;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Items whose Unbreaking ignores all wear. What they wore before that is repaired, so they show no durability bar. */
public final class NeverWears {
    private NeverWears() {
    }

    public static boolean isLevel(int unbreaking) {
        return unbreaking >= UnbreakingRule.MAX_LEVEL
                && TemperConfig.get(Settings.UNBREAKING_UP_TO_FIVE) && TemperConfig.get(Settings.UNBREAKING_FIVE_NEVER_WEARS);
    }

    /** Brittle has its price at any level of Unbreaking. */
    public static boolean appliesTo(ItemStack stack) {
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            if (entry.getKey().is(Enchantments.UNBREAKING)) {
                return isLevel(entry.getIntValue()) && !Curses.isBrittle(stack);
            }
        }
        return false;
    }

    public static void repairFully(ItemStack stack) {
        if (stack.isDamaged() && appliesTo(stack) && !Curses.refusesRepair(stack)) {
            stack.setDamageValue(0);
        }
    }

    /** For items that were worn when they got here some other way. Armour that players can wear out has to be mended. */
    public static void repairCarried(ItemStack stack) {
        if (stack.isDamaged() && !PvpArmorWear.concerns(stack)) {
            repairFully(stack);
        }
    }
}
