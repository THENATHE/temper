package com.thenathe.temper.curse;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.enchantment.CustomEnchantments;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** What the curses on an item mean for it. With {@code cursed_bargains} off only the game's own two are left, as the game has them. */
public final class Curses {
    private static final int BRITTLE_PROGRESS = 2;

    private Curses() {
    }

    public static boolean areBargains() {
        return TemperConfig.get(Settings.CURSED_BARGAINS);
    }

    /** Looks at the item itself, so a broken one counts too. */
    private static boolean hasAny(ItemStack stack, Predicate<Holder<Enchantment>> wanted) {
        for (Holder<Enchantment> enchantment : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).keySet()) {
            if (wanted.test(enchantment)) {
                return true;
            }
        }
        return false;
    }

    /** One of the game's own curses, as long as it brings something with it. */
    static boolean isBargain(ItemStack stack, ResourceKey<Enchantment> curse) {
        return areBargains() && hasAny(stack, enchantment -> enchantment.is(curse));
    }

    /** Whether the item can't be taken off once it is worn. */
    public static boolean isBound(ItemStack stack) {
        return hasAny(stack, enchantment -> enchantment.value().effects().has(EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)
                && !CustomEnchantments.isSwitchedOff(enchantment));
    }

    /**
     * Whether nothing may restore the item's durability until the curse is lifted. That goes for a broken item too. Items
     * joined while Refusal was switched off can have Brittle as well, which then is the one that works.
     */
    public static boolean refusesRepair(ItemStack stack) {
        return CustomEnchantments.isEnabled(CustomEnchantments.REFUSAL) && hasAny(stack, enchantment -> enchantment.is(CustomEnchantments.REFUSAL.key()))
                && !isBrittle(stack);
    }

    /** Whether every use wears the item, whatever its Unbreaking. */
    public static boolean isBrittle(ItemStack stack) {
        return CustomEnchantments.isEnabled(CustomEnchantments.BRITTLE) && hasAny(stack, enchantment -> enchantment.is(CustomEnchantments.BRITTLE.key()));
    }

    public static boolean hasRedName(ItemStack stack) {
        return areBargains() && TemperConfig.get(Settings.CURSED_NAMES_RED)
                && hasAny(stack, enchantment -> enchantment.is(EnchantmentTags.CURSE) && !CustomEnchantments.isSwitchedOff(enchantment));
    }

    /**
     * The progress an item makes when it would earn {@code points} without its curses.
     *
     * @param roll a random number from 0 up to, but not including, 1, which settles what isn't a whole point
     */
    public static int progress(ItemStack stack, int points, float roll) {
        double result = points;
        if (CustomEnchantments.level(stack, CustomEnchantments.BRITTLE) > 0) {
            result *= BRITTLE_PROGRESS;
        }
        if (isBargain(stack, Enchantments.VANISHING_CURSE)) {
            result += result * TemperConfig.get(Settings.CURSE_VANISHING_PROGRESS_PERCENT) / 100;
        }
        return (int) Math.min(Integer.MAX_VALUE, result + roll);
    }
}
