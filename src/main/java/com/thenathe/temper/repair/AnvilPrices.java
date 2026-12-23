package com.thenathe.temper.repair;

import com.thenathe.temper.swapping.RestingEnchantments;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** What anvil work costs in levels, and how much of that comes from earlier work. */
public final class AnvilPrices {
    /** The game sends prices to players as short numbers, so a higher one would arrive as something else. */
    public static final int HIGHEST = Short.MAX_VALUE;

    private AnvilPrices() {
    }

    /** What each of the finished item's levels costs on the game's own scale, whatever was done to the two items before. */
    public static int byResult(ItemEnchantments active, ItemStack input, ItemStack addition, Map<ResourceKey<Enchantment>, Integer> setAside,
            HolderLookup.Provider registries) {
        long price = 0;
        Map<ResourceKey<Enchantment>, Integer> resting = new HashMap<>(setAside);
        RestingEnchantments.on(input).levels().forEach((key, level) -> resting.merge(key, level, Math::max));
        RestingEnchantments.on(addition).levels().forEach((key, level) -> resting.merge(key, level, Math::max));
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : active.entrySet()) {
            price += forLevels(entry.getKey(), entry.getIntValue());
            entry.getKey().unwrapKey().ifPresent(resting::remove);
        }
        HolderLookup<Enchantment> known = registries.lookupOrThrow(Registries.ENCHANTMENT);
        for (Map.Entry<ResourceKey<Enchantment>, Integer> entry : resting.entrySet()) {
            price += known.get(entry.getKey()).map(enchantment -> forLevels(enchantment, entry.getValue())).orElse(0L);
        }
        return (int) Math.clamp(price, 1, HIGHEST - 1);
    }

    private static long forLevels(Holder<Enchantment> enchantment, int level) {
        return (long) enchantment.value().getAnvilCost() * level;
    }

    public static int priorWork(ItemStack input, ItemStack addition) {
        long work = (long) input.getOrDefault(DataComponents.REPAIR_COST, 0) + addition.getOrDefault(DataComponents.REPAIR_COST, 0);
        return (int) Math.clamp(work, 0, HIGHEST);
    }
}
