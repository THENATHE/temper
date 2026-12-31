package com.thenathe.temper.loot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Where each tier of enchantments can be found: every table knows the common ones, whoever deals in books or hides them
 * has the rare ones, and a unique one is only in its home, see {@link AddedRolls}. This is applied to the game's own
 * enchantment tags as those are loaded, so everything that reads the tags follows, including other mods.
 */
public final class LootCategories {
    public enum Category {
        COMMON, RARE, UNIQUE, CURSE
    }

    private static final Map<String, Set<Category>> PLACES = Map.of(
            // What the table knows is what the game calls not treasure, as in the game's own tags.
            "minecraft:in_enchanting_table", Set.of(Category.COMMON),
            "minecraft:non_treasure", Set.of(Category.COMMON),
            "minecraft:treasure", Set.of(Category.RARE, Category.UNIQUE, Category.CURSE),
            // A smith sells what any table could have made.
            "minecraft:on_traded_equipment", Set.of(Category.COMMON),
            // Books are only worth finding or buying for what the table doesn't know yet.
            "minecraft:tradeable", Set.of(Category.RARE),
            "temper:found_in_books", Set.of(Category.RARE),
            // Gear that was used by somebody else can have either.
            "minecraft:on_mob_spawn_equipment", Set.of(Category.COMMON, Category.RARE),
            "minecraft:on_random_loot", Set.of(Category.COMMON, Category.RARE, Category.CURSE));

    /** The tags that make an enchantment obtainable. */
    private static final Set<String> SOURCES = Set.of(
            "minecraft:in_enchanting_table", "minecraft:tradeable", "minecraft:on_traded_equipment", "minecraft:on_random_loot",
            "temper:found_in_books", "minecraft:on_mob_spawn_equipment");

    private LootCategories() {
    }

    /**
     * Puts each categorised enchantment in exactly the places its category belongs. Enchantments in no category,
     * such as Mending or another mod's, stay wherever their own data put them.
     */
    public static <T> void rearrange(Map<String, List<T>> tags, Map<Category, List<T>> categories) {
        Set<T> categorised = new HashSet<>();
        categories.values().forEach(categorised::addAll);
        tags.put("temper:found_in_books", tags.getOrDefault("minecraft:on_random_loot", List.of()));

        PLACES.forEach((tag, allowed) -> {
            Set<T> members = new LinkedHashSet<>(tags.getOrDefault(tag, List.of()));
            members.removeAll(categorised);
            for (Category category : Category.values()) {
                if (allowed.contains(category)) {
                    members.addAll(categories.getOrDefault(category, List.of()));
                }
            }
            tags.put(tag, List.copyOf(members));
        });
    }

    /** Takes one enchantment out of everything that could give it. */
    public static <T> void withdraw(Map<String, List<T>> tags, T enchantment) {
        for (String tag : SOURCES) {
            List<T> members = new ArrayList<>(tags.getOrDefault(tag, List.of()));
            if (members.remove(enchantment)) {
                tags.put(tag, List.copyOf(members));
            }
        }
    }

    static Map<String, Set<Category>> places() {
        return new HashMap<>(PLACES);
    }
}
