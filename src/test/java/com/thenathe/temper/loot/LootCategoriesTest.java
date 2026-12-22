package com.thenathe.temper.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenathe.temper.loot.LootCategories.Category;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LootCategoriesTest {
    private static final Map<Category, List<String>> CATEGORIES = Map.of(
            Category.COMMON, List.of("sharpness"),
            Category.UNCOMMON, List.of("smite"),
            Category.RARE, List.of("fortune"),
            Category.UNIQUE, List.of("swift_sneak"),
            Category.CURSE, List.of("binding"));

    private static Map<String, List<String>> tags() {
        Map<String, List<String>> tags = new HashMap<>();
        tags.put("minecraft:in_enchanting_table", List.of("sharpness", "smite", "fortune", "modded"));
        tags.put("minecraft:on_random_loot", List.of("sharpness", "binding", "mending"));
        tags.put("minecraft:tradeable", List.of("sharpness", "mending"));
        return tags;
    }

    @Test
    void eachCategoryGoesWhereItBelongs() {
        Map<String, List<String>> tags = tags();
        LootCategories.rearrange(tags, CATEGORIES);
        assertEquals(Set.of("sharpness", "modded"), Set.copyOf(tags.get("minecraft:in_enchanting_table")));
        assertEquals(Set.of("smite", "mending"), Set.copyOf(tags.get("minecraft:tradeable")));
        assertEquals(Set.of("smite", "fortune", "mending"), Set.copyOf(tags.get("temper:on_random_loot_books")));
        assertEquals(Set.of("sharpness", "smite", "fortune", "binding", "mending"), Set.copyOf(tags.get("minecraft:on_random_loot")));
        assertTrue(tags.get("minecraft:treasure").contains("swift_sneak"));
    }

    @Test
    void aWithdrawnEnchantmentHasNoSourceLeft() {
        Map<String, List<String>> tags = tags();
        LootCategories.rearrange(tags, CATEGORIES);
        LootCategories.withdraw(tags, "mending");
        assertFalse(tags.values().stream().anyMatch(members -> members.contains("mending")));
    }
}
