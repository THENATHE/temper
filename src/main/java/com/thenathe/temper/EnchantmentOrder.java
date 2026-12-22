package com.thenathe.temper;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;

public final class EnchantmentOrder {
    private EnchantmentOrder() {
    }

    /** Every enchantment, in the order the game's tooltips list them. */
    public static List<Holder<Enchantment>> inTooltips(HolderLookup.Provider registries) {
        HolderLookup.RegistryLookup<Enchantment> lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        List<Holder<Enchantment>> ordered = new ArrayList<>();
        lookup.get(EnchantmentTags.TOOLTIP_ORDER).map(HolderSet.Named::stream).ifPresent(stream -> stream.forEach(ordered::add));
        lookup.listElements().filter(enchantment -> !ordered.contains(enchantment)).forEach(ordered::add);
        return ordered;
    }
}
