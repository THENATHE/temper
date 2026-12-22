package com.thenathe.temper.loot;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.loot.LootCategories.Category;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantments;

/** Applies the loot rework and a switched-off Mending to the enchantment tags read from data packs. */
public final class EnchantmentTagRules {
    private EnchantmentTagRules() {
    }

    /** @param tags every enchantment tag by id, as loaded */
    public static <T> Map<Identifier, List<T>> apply(Map<Identifier, List<T>> tags) {
        Map<String, List<T>> byName = new HashMap<>();
        tags.forEach((id, members) -> byName.put(id.toString(), members));
        if (TemperConfig.get(Settings.LOOT_REWORK)) {
            LootCategories.rearrange(byName, categories(tags));
        }
        if (TemperConfig.get(Settings.MENDING) == MendingMode.OFF) {
            tags.values().stream().flatMap(List::stream)
                    .filter(member -> member instanceof Holder<?> holder && holder.unwrapKey().filter(Enchantments.MENDING::equals).isPresent())
                    .findFirst()
                    .ifPresent(mending -> LootCategories.withdraw(byName, mending));
        }
        Map<Identifier, List<T>> result = new HashMap<>();
        byName.forEach((name, members) -> result.put(Identifier.parse(name), members));
        return result;
    }

    private static <T> Map<Category, List<T>> categories(Map<Identifier, List<T>> tags) {
        Map<Category, List<T>> categories = new EnumMap<>(Category.class);
        categories.put(Category.COMMON, members(tags, TemperTags.COMMON));
        categories.put(Category.UNCOMMON, members(tags, TemperTags.UNCOMMON));
        categories.put(Category.RARE, members(tags, TemperTags.RARE));
        categories.put(Category.UNIQUE, members(tags, TemperTags.UNIQUE));
        categories.put(Category.CURSE, members(tags, EnchantmentTags.CURSE));
        return categories;
    }

    private static <T> List<T> members(Map<Identifier, List<T>> tags, TagKey<?> tag) {
        return tags.getOrDefault(tag.location(), List.of());
    }
}
