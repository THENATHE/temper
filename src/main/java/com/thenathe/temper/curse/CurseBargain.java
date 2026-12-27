package com.thenathe.temper.curse;

import com.thenathe.temper.EnchantmentOrder;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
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
        List<Holder<Enchantment>> curses = EnchantmentOrder.inTooltips(registries).stream()
                .filter(enchantment -> enchantment.is(EnchantmentTags.CURSE)).toList();
        Predicate<Holder<Enchantment>> fits = curse -> !DisabledEnchantments.isDisabled(curse) && WiderEnchantments.accepts(stack, curse);
        return CurseRules.possible(curses, present.keySet(), fits, (curse, other) -> !Enchantment.areCompatible(curse, other));
    }

    /** What is left of a price. Unless bargains are set to be free, something that costs levels never comes for none: lifting the curse gives an echo shard. */
    public static int price(int full) {
        int percent = TemperConfig.get(Settings.CURSED_PRICE_PERCENT);
        int reduced = full * percent / 100;
        return full > 0 && percent > 0 ? Math.max(1, reduced) : reduced;
    }

    public static void seal(ItemStack stack, HolderLookup.Provider registries, RandomSource random) {
        Util.getRandomSafe(possible(stack, registries), random).ifPresent(curse -> stack.enchant(curse, 1));
    }
}
