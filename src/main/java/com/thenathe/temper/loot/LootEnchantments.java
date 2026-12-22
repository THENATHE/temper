package com.thenathe.temper.loot;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.leveling.ItemProgress;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;

/** Changes to how loot tables enchant what they give. */
public final class LootEnchantments {
    private LootEnchantments() {
    }

    /** What a loot table may choose from for this item: books have a list of their own, and nothing switched off is given. */
    public static Optional<HolderSet<Enchantment>> options(Optional<HolderSet<Enchantment>> options, ItemStack stack, HolderLookup.Provider registries) {
        if (options.isEmpty()) {
            return options;
        }
        HolderSet<Enchantment> chosen = options.get();
        boolean isOrdinaryLoot = chosen.unwrapKey().filter(EnchantmentTags.ON_RANDOM_LOOT::equals).isPresent();
        if (isOrdinaryLoot && stack.is(Items.BOOK) && TemperConfig.get(Settings.LOOT_REWORK)) {
            chosen = registries.lookupOrThrow(Registries.ENCHANTMENT).get(TemperTags.ON_RANDOM_LOOT_BOOKS)
                    .<HolderSet<Enchantment>>map(books -> books).orElse(chosen);
        }
        if (chosen.stream().anyMatch(DisabledEnchantments::isDisabled)) {
            chosen = HolderSet.direct(chosen.stream().filter(enchantment -> !DisabledEnchantments.isDisabled(enchantment)).toList());
        }
        return Optional.of(chosen);
    }

    /** Found gear comes with some progress; books never have any. */
    public static ItemStack withPastUse(ItemStack stack, RandomSource random) {
        if (!stack.is(Items.ENCHANTED_BOOK)) {
            ItemProgress.addPastUse(stack, random);
        }
        return stack;
    }

    /** The level an enchantment gets on this item when anything puts it there at {@code level}. */
    public static int levelWhenApplied(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        if (enchantment.is(TemperTags.KEEPS_VANILLA_LEVELS)) {
            return level;
        }
        if (stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK)) {
            return Math.min(level, 1);
        }
        return stack.is(TemperTags.STARTS_AT_MAXIMUM) ? enchantment.value().getMaxLevel() : level;
    }
}
