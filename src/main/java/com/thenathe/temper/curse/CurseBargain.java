package com.thenathe.temper.curse;

import com.thenathe.temper.EnchantmentOrder;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Paying part of an enchanting table's price by taking a random curse. */
public final class CurseBargain {
    private CurseBargain() {
    }

    /** The curses that could come with the next bargain. Without any the table makes no bargain, and it never curses a book. */
    public static List<Holder<Enchantment>> possible(ItemStack stack, HolderLookup.Provider registries) {
        if (!Curses.areBargains() || stack.isEmpty() || stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK)) {
            return List.of();
        }
        return fitting(stack, registries);
    }

    static List<Holder<Enchantment>> fitting(ItemStack stack, HolderLookup.Provider registries) {
        ItemEnchantments present = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        return EnchantmentOrder.inTooltips(registries).stream()
                .filter(enchantment -> enchantment.is(EnchantmentTags.CURSE) && !DisabledEnchantments.isDisabled(enchantment))
                .filter(curse -> present.getLevel(curse) == 0 && WiderEnchantments.accepts(stack, curse))
                .filter(curse -> EnchantmentHelper.isEnchantmentCompatible(present.keySet(), curse))
                .toList();
    }

    /** What is left of a price, in favour of whoever takes the curse. */
    public static int price(int full) {
        return full * TemperConfig.get(Settings.CURSED_PRICE_PERCENT) / 100;
    }

    public static void seal(ItemStack stack, HolderLookup.Provider registries, RandomSource random) {
        Util.getRandomSafe(possible(stack, registries), random).ifPresent(curse -> {
            stack.enchant(curse, 1);
            stack.set(TemperComponents.BARGAINED_CURSE, Unit.INSTANCE);
        });
    }

    public static boolean isBargained(ItemStack stack) {
        return stack.has(TemperComponents.BARGAINED_CURSE);
    }

    /** Curses pass to what is made of two items, and so does the mark that they were cheap. */
    public static void passOn(ItemStack first, ItemStack second, ItemStack result) {
        if (!result.isEmpty() && (isBargained(first) || isBargained(second))) {
            result.set(TemperComponents.BARGAINED_CURSE, Unit.INSTANCE);
        }
    }
}
