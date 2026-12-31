package com.thenathe.temper.curse;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/** Curses on gear that is found. */
public final class CursedLoot {
    private CursedLoot() {
    }

    /**
     * Leaves loot only one curse to pick from, a different one each time. Every one of them would otherwise be as likely
     * as any enchantment, and most of what is found would be cursed.
     */
    public static Optional<HolderSet<Enchantment>> withOneCurse(Optional<HolderSet<Enchantment>> options, ItemStack stack, RandomSource random) {
        if (options.isEmpty() || !Curses.areBargains()) {
            return options;
        }
        List<Holder<Enchantment>> curses = options.get().stream()
                .filter(enchantment -> enchantment.is(EnchantmentTags.CURSE))
                .filter(curse -> stack.is(Items.BOOK) || curse.value().canEnchant(stack)).toList();
        if (curses.size() < 2) {
            return options;
        }
        Holder<Enchantment> chosen = Util.getRandom(curses, random);
        return Optional.of(HolderSet.direct(options.get().stream()
                .filter(enchantment -> enchantment.equals(chosen) || !enchantment.is(EnchantmentTags.CURSE)).toList()));
    }

    /** The best gear is sometimes better than that, and cursed. Traders and creatures, whose gear comes from other lists, never have it. */
    public static void maybeCurse(ItemStack stack, Optional<HolderSet<Enchantment>> options, RandomSource random, HolderLookup.Provider registries) {
        boolean isOrdinaryLoot = options.flatMap(HolderSet::unwrapKey).filter(EnchantmentTags.ON_RANDOM_LOOT::equals).isPresent();
        if (isOrdinaryLoot && stack.is(TemperTags.BEST_LOOT) && Curses.areBargains() && TemperConfig.get(Settings.ENCHANTMENTS_HAVE_PLACES)
                && random.nextInt(100) < TemperConfig.get(Settings.CURSED_LOOT_PERCENT)) {
            improveAndCurse(stack, random, registries);
        }
    }

    static void improveAndCurse(ItemStack stack, RandomSource random, HolderLookup.Provider registries) {
        EnchantmentHelper.updateEnchantments(stack, levels -> List.copyOf(levels.keySet()).stream().filter(CursedLoot::canImprove)
                .forEach(enchantment -> levels.set(enchantment, Math.min(levels.getLevel(enchantment) + 1, enchantment.value().getMaxLevel()))));
        if (EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream().noneMatch(enchantment -> enchantment.is(EnchantmentTags.CURSE))) {
            Util.getRandomSafe(CurseBargain.fitting(stack, registries), random).ifPresent(curse -> stack.enchant(curse, 1));
        }
    }

    private static boolean canImprove(Holder<Enchantment> enchantment) {
        return !enchantment.is(EnchantmentTags.CURSE) && !enchantment.is(Enchantments.MENDING)
                && !enchantment.is(TemperTags.KEEPS_VANILLA_LEVELS) && !DisabledEnchantments.isDisabled(enchantment);
    }
}
