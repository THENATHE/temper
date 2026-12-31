package com.thenathe.temper.loot;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.leveling.ItemProgress;
import java.util.ArrayList;
import java.util.List;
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
            return withoutDisabledFromAll(registries);
        }
        HolderSet<Enchantment> chosen = options.get();
        boolean isOrdinaryLoot = chosen.unwrapKey().filter(EnchantmentTags.ON_RANDOM_LOOT::equals).isPresent();
        if (isOrdinaryLoot && stack.is(Items.BOOK) && TemperConfig.get(Settings.ENCHANTMENTS_HAVE_PLACES)) {
            chosen = booksForAnyChest(registries).orElse(chosen);
        }
        HolderSet<Enchantment> enabled = withoutDisabled(chosen);
        // A chest that only ever offered Mending gives an ordinary book instead.
        if (enabled.size() == 0 && chosen.size() > 0) {
            enabled = withoutDisabled(booksForAnyChest(registries).orElse(enabled));
        }
        return Optional.of(enabled);
    }

    private static Optional<HolderSet<Enchantment>> booksForAnyChest(HolderLookup.Provider registries) {
        return registries.lookupOrThrow(Registries.ENCHANTMENT).get(TemperTags.FOUND_IN_BOOKS).map(books -> books);
    }

    /** A loot table that names no enchantments picks from all of them, which only needs a list when some are switched off. */
    private static Optional<HolderSet<Enchantment>> withoutDisabledFromAll(HolderLookup.Provider registries) {
        List<Holder<Enchantment>> all = new ArrayList<>(registries.lookupOrThrow(Registries.ENCHANTMENT).listElements().toList());
        return all.removeIf(DisabledEnchantments::isDisabled) ? Optional.of(HolderSet.direct(all)) : Optional.empty();
    }

    private static HolderSet<Enchantment> withoutDisabled(HolderSet<Enchantment> enchantments) {
        if (enchantments.stream().noneMatch(DisabledEnchantments::isDisabled)) {
            return enchantments;
        }
        return HolderSet.direct(enchantments.stream().filter(enchantment -> !DisabledEnchantments.isDisabled(enchantment)).toList());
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
        return ItemProgress.holdsProgress(stack, enchantment) ? level : enchantment.value().getMaxLevel();
    }
}
