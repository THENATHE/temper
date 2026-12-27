package com.thenathe.temper;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class TemperTags {
    /** Items that earn every level at the basic rate, however durable they are. */
    public static final TagKey<Item> LEVELS_AT_BASIC_RATE = item("levels_at_basic_rate");
    /** Worn items that earn progress from the wear they take and from kills. */
    public static final TagKey<Item> LEVELS_AS_ARMOR = item("levels_as_armor");
    /** Items that can't earn progress, so whatever is put on them starts at its maximum. */
    public static final TagKey<Item> STARTS_AT_MAXIMUM = item("starts_at_maximum");
    /** Items whose pinnacle marker shows a sword; axes are judged by their enchantments instead. */
    public static final TagKey<Item> WEAPONS = item("weapons");
    /** Gold gear, which levels faster. */
    public static final TagKey<Item> LEVELS_AS_GOLD = item("levels_as_gold");
    /** What the enchanting table takes as payment beside levels. */
    public static final TagKey<Item> TABLE_PAYMENT = item("table_payment");
    /** Netherite gear, which diamonds repair. */
    public static final TagKey<Item> REPAIRED_WITH_DIAMOND = item("repaired_with_diamond");

    /** Gear worth going far for, which can be found with higher levels and a curse. */
    public static final TagKey<Item> BEST_LOOT = item("best_loot");

    /** Blocks that count as books around an enchanting table when bookshelf placement is on. */
    public static final TagKey<Block> TABLE_BOOKS = block("table_books");
    /** Blocks near an enchanting table that let it move enchantments onto books. */
    public static final TagKey<Block> MOVES_ENCHANTMENTS = block("moves_enchantments");
    /** Blocks that take a tool's work without asking the tool, such as TNT and pumpkins. */
    public static final TagKey<Block> WORKED_BY_TOOLS = block("worked_by_tools");

    /** Crops that Replanting harvests. They need a property called {@code age}, and are ripe at its highest value. */
    public static final TagKey<Block> REPLANTED_CROPS = block("replanted_crops");

    /** Meat that Butcher gets one more of. */
    public static final TagKey<Item> BUTCHERED_MEATS = item("butchered_meats");
    /** Creatures that only the Bane of Arthropods pinnacle works on, besides the game's own. */
    public static final TagKey<EntityType<?>> BANE_PINNACLE_TARGETS =
            TagKey.create(Registries.ENTITY_TYPE, Temper.id("bane_of_arthropods_pinnacle"));

    /** Creatures whose defeat counts for worn armour although they aren't monsters. */
    public static final TagKey<EntityType<?>> COUNTS_AS_HOSTILE = TagKey.create(Registries.ENTITY_TYPE, Temper.id("counts_as_hostile"));

    /** Enchantments that keep vanilla's way of getting levels. */
    public static final TagKey<Enchantment> KEEPS_VANILLA_LEVELS = enchantment("keeps_vanilla_levels");
    /** Enchantments that nobody would want off, so players can't switch them off. They can still be swapped for a rival. */
    public static final TagKey<Enchantment> ALWAYS_ON = enchantment("always_on");
    public static final TagKey<Enchantment> COMMON = enchantment("loot/common");
    public static final TagKey<Enchantment> UNCOMMON = enchantment("loot/uncommon");
    public static final TagKey<Enchantment> RARE = enchantment("loot/rare");
    public static final TagKey<Enchantment> UNIQUE = enchantment("loot/unique");
    /** Stands in for vanilla's {@code on_random_loot} when the loot is a book. */
    public static final TagKey<Enchantment> ON_RANDOM_LOOT_BOOKS = enchantment("on_random_loot_books");

    /** Structures whose shelves hold an enchanted book now and then. */
    public static final TagKey<Structure> SHELF_BOOKS = structure("shelf_books");
    /** Structures that never have such books, also when they come from another mod. */
    public static final TagKey<Structure> NO_SHELF_BOOKS = structure("no_shelf_books");
    /** Blocks that can turn into a chiseled bookshelf with such a book. */
    public static final TagKey<Block> SHELVES_FOR_BOOKS = block("shelves_for_books");

    /** What horses, wolves and nautiluses wear. */
    public static final TagKey<Item> ANIMAL_ARMOR = item("animal_armor");
    public static final TagKey<Item> NAUTILUS_ARMOR = item("nautilus_armor");
    /** What Temper lets each kind of item take although the game doesn't. */
    public static final TagKey<Enchantment> ON_BOWS = enchantment("on_bows");
    public static final TagKey<Enchantment> ON_CROSSBOWS = enchantment("on_crossbows");
    public static final TagKey<Enchantment> ON_ANIMAL_ARMOR = enchantment("on_animal_armor");
    /** What animals' armour needs for a pinnacle upgrade. Anything else it can take, from Temper or elsewhere, is a choice. */
    public static final TagKey<Enchantment> NEEDED_ON_ANIMAL_ARMOR = enchantment("needed_on_animal_armor");

    private TemperTags() {
    }

    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, Temper.id(name));
    }

    private static TagKey<Block> block(String name) {
        return TagKey.create(Registries.BLOCK, Temper.id(name));
    }

    private static TagKey<Enchantment> enchantment(String name) {
        return TagKey.create(Registries.ENCHANTMENT, Temper.id(name));
    }

    private static TagKey<Structure> structure(String name) {
        return TagKey.create(Registries.STRUCTURE, Temper.id(name));
    }
}
