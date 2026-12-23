package com.thenathe.temper.loot;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.durability.DisabledEnchantments;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

/** Picks the enchantment for every book that Temper itself puts in a shelf or a trade. */
public final class EnchantmentBooks {
    private static final int COMMON_WEIGHT = 10;
    private static final int UNCOMMON_WEIGHT = 5;
    private static final int RARE_WEIGHT = 2;

    private EnchantmentBooks() {
    }

    /** A book at level I that chests could also hold, or nothing if none of those is {@code wanted}. */
    public static Optional<ItemStack> random(HolderLookup.Provider registries, RandomSource random, Predicate<Holder<Enchantment>> wanted) {
        return WeightedRandom.getRandomItem(random, possible(registries, wanted), EnchantmentBooks::weight)
                .map(enchantment -> EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1)));
    }

    public static List<Holder<Enchantment>> possible(HolderLookup.Provider registries, Predicate<Holder<Enchantment>> wanted) {
        return registries.lookupOrThrow(Registries.ENCHANTMENT).get(TemperTags.ON_RANDOM_LOOT_BOOKS)
                .map(HolderSet.Named::stream).stream().flatMap(stream -> stream)
                .filter(EnchantmentBooks::canBeGiven)
                .filter(wanted)
                .toList();
    }

    private static boolean canBeGiven(Holder<Enchantment> enchantment) {
        return !enchantment.is(EnchantmentTags.CURSE) && !DisabledEnchantments.isDisabled(enchantment);
    }

    /** The categories use the game's own scale, so that enchantments in none of them, such as another mod's, fit in. */
    private static int weight(Holder<Enchantment> enchantment) {
        if (enchantment.is(TemperTags.COMMON)) {
            return COMMON_WEIGHT;
        }
        if (enchantment.is(TemperTags.UNCOMMON)) {
            return UNCOMMON_WEIGHT;
        }
        return enchantment.is(TemperTags.RARE) ? RARE_WEIGHT : enchantment.value().getWeight();
    }
}
