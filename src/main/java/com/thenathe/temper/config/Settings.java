package com.thenathe.temper.config;

import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.leveling.ProgressSource;
import com.thenathe.temper.repair.RepairOverride;
import java.util.List;
import net.minecraft.resources.Identifier;

/** Every setting Temper has, in the order the file lists them. The README describes each one for players. */
public final class Settings {
    public static final Setting<Boolean> TABLE_REWORK = Setting.flag("table_rework", true);
    public static final Setting<Boolean> BOOKSHELF_PLACEMENT = Setting.flag("bookshelf_placement", true);
    public static final Setting<Boolean> DURABILITY_REWORK = Setting.flag("durability_rework", true).onWorldLoad();
    public static final Setting<Boolean> LOOT_REWORK = Setting.flag("loot_rework", true).onWorldLoad();
    public static final Setting<Boolean> NO_ANVIL_BOOKS = Setting.flag("no_anvil_books", true);
    public static final Setting<Boolean> GUARANTEED_DROPS = Setting.flag("guaranteed_drops", false);
    /** Shows the progress bars to everyone, whatever they chose themselves. */
    public static final Setting<Boolean> ALWAYS_SHOW_PROGRESS = Setting.flag("always_show_progress", false);
    public static final Setting<Boolean> RANDOMIZED_LIBRARIANS = Setting.flag("randomized_librarians", true);

    public static final Setting<MendingMode> MENDING = Setting.mending("mending", MendingMode.KEEPS).onWorldLoad();
    /** How often over an item's full durability has to be repaired before Mending reaches II, in the mode where it grows. */
    public static final Setting<Double> MENDING_GROWTH_REPAIRS = Setting.decimal("mending_growth_repairs", 1.0, 0.01, 100);
    /** Off: Unbreaking V ignores 80% of wear instead of all of it. */
    public static final Setting<Boolean> UNBREAKING_FIVE_NEVER_WEARS = Setting.flag("unbreaking_five_never_wears", true).onWorldLoad();

    /** Whether Mending does something else for items that no longer wear, which the settings after this one choose. */
    public static final Setting<Boolean> MENDING_PERKS = Setting.flag("mending_perks", false);
    public static final Setting<Integer> MENDING_PERK_EXPERIENCE_PERCENT = Setting.number("mending_perk_experience_percent", 10, 0, 1000);
    public static final Setting<Integer> MENDING_PERK_LOOTING_PERCENT = Setting.number("mending_perk_looting_percent", 25, 0, 100);
    public static final Setting<Integer> MENDING_PERK_FORTUNE_PERCENT = Setting.number("mending_perk_fortune_percent", 25, 0, 100);
    public static final Setting<Boolean> MENDING_PERK_NO_DESPAWN = Setting.flag("mending_perk_no_despawn", true);
    public static final Setting<Boolean> MENDING_PERK_LAVA_PROOF = Setting.flag("mending_perk_lava_proof", true);

    public static final Setting<Boolean> SWORD_ENCHANTMENTS_ON_AXES = Setting.flag("sword_enchantments_on_axes", true);
    public static final Setting<Boolean> SWORD_ENCHANTMENTS_ON_TRIDENTS = Setting.flag("sword_enchantments_on_tridents", true);
    public static final Setting<Boolean> MENDING_WITH_INFINITY = Setting.flag("mending_with_infinity", true);

    /** An item can hold enchantments that exclude each other, with all but one of them at rest. */
    public static final Setting<Boolean> SWAPPABLE_ENCHANTMENTS = Setting.flag("swappable_enchantments", false);

    public static final Setting<Boolean> MATERIAL_REPAIR = Setting.flag("material_repair", true);
    public static final Setting<Boolean> FREE_RENAMES = Setting.flag("free_renames", true);
    public static final Setting<List<RepairOverride>> REPAIR_OVERRIDES = Setting.repairs("repair_overrides");

    /** An item and netherite scrap, for free in a grindstone and for levels in an anvil. */
    public static final Setting<Boolean> SCRAP_CLEARS_COST = Setting.flag("scrap_clears_cost", true);
    public static final Setting<Integer> SCRAP_ANVIL_COST = Setting.number("scrap_anvil_cost", 1, 0, 39);
    /** A cursed item and an amethyst shard in a grindstone or a smithing table. */
    public static final Setting<Boolean> CURSE_CLEANSER = Setting.flag("curse_cleanser", true);

    public static final Setting<Boolean> PINNACLE = Setting.flag("pinnacle", true).onWorldLoad();
    public static final Setting<Integer> PINNACLE_BASE_COST = Setting.number("pinnacle_base_cost", 30, 0, 1000);
    public static final Setting<Integer> PINNACLE_COST_STEP = Setting.number("pinnacle_cost_step", 5, 0, 1000);
    /** 0 for as many as the item has enchantments that can go up. */
    public static final Setting<Integer> PINNACLE_PER_ITEM = Setting.number("pinnacle_per_item", 1, 0, 64);
    /** Enchantments that a finished item may lack and that an upgrade never raises. */
    public static final Setting<List<Identifier>> PINNACLE_EXCLUDED = Setting.identifiers("pinnacle_excluded", List.of(
            Identifier.withDefaultNamespace("mending"),
            Identifier.withDefaultNamespace("thorns"),
            Identifier.withDefaultNamespace("fire_aspect"),
            Identifier.withDefaultNamespace("punch"),
            Identifier.withDefaultNamespace("knockback")));

    public static final Setting<Boolean> SILK_TOUCH_PINNACLE = Setting.flag("silk_touch_pinnacle", false);
    /** What Silk Touch II picks up. */
    public static final Setting<List<String>> SILK_TOUCH_PINNACLE_BLOCKS = Setting.names("silk_touch_pinnacle_blocks", List.of(
            "minecraft:budding_amethyst", "minecraft:spawner", "minecraft:farmland", "minecraft:dirt_path"));

    /** Every item stays when it runs out of durability, with or without Mending. Only beside Mending modes that leave it to the item. */
    public static final Setting<Boolean> BROKEN_FOR_ALL = Setting.flag("broken_for_all", false);
    /** Hits from other players still wear armour that otherwise never wears out, and can break it. */
    public static final Setting<Boolean> PVP_ARMOR_WEAR = Setting.flag("pvp_armor_wear", false);

    /** Whether the enchanting table takes books of what an item already has as progress. */
    public static final Setting<Boolean> FEED_BOOKS = Setting.flag("feed_books", true);
    /** What such a book is worth, in percent of the way to the next level. */
    public static final Setting<Integer> FEED_BOOKS_PERCENT = Setting.number("feed_books_percent", 25, 1, 100);
    /** The same for enchantments any table sells, whose books cost next to nothing. */
    public static final Setting<Integer> FEED_BOOKS_COMMON_PERCENT = Setting.number("feed_books_common_percent", 10, 1, 100);
    public static final Setting<ProgressSource> PROGRESS_SOURCE = Setting.choice("progress_source", ProgressSource.class, ProgressSource.WEAR);
    public static final Setting<Boolean> GOLD_LEVELS_FASTER = Setting.flag("gold_levels_faster", true);
    /** How many times as fast as other gear. */
    public static final Setting<Integer> GOLD_LEVELING_SPEED = Setting.number("gold_leveling_speed", 2, 1, 100);
    public static final Setting<Boolean> GILDED_UPGRADE = Setting.flag("gilded_upgrade", true).onWorldLoad();
    public static final Setting<Boolean> ITEM_HISTORY = Setting.flag("item_history", true);

    public static final List<Setting<?>> ALL = List.of(
            TABLE_REWORK, BOOKSHELF_PLACEMENT, DURABILITY_REWORK, LOOT_REWORK, NO_ANVIL_BOOKS, GUARANTEED_DROPS, RANDOMIZED_LIBRARIANS,
            ALWAYS_SHOW_PROGRESS, MENDING, MENDING_GROWTH_REPAIRS, UNBREAKING_FIVE_NEVER_WEARS,
            MENDING_PERKS, MENDING_PERK_EXPERIENCE_PERCENT, MENDING_PERK_LOOTING_PERCENT, MENDING_PERK_FORTUNE_PERCENT,
            MENDING_PERK_NO_DESPAWN, MENDING_PERK_LAVA_PROOF,
            SWORD_ENCHANTMENTS_ON_AXES, SWORD_ENCHANTMENTS_ON_TRIDENTS, MENDING_WITH_INFINITY, SWAPPABLE_ENCHANTMENTS,
            MATERIAL_REPAIR, FREE_RENAMES, REPAIR_OVERRIDES, SCRAP_CLEARS_COST, SCRAP_ANVIL_COST, CURSE_CLEANSER,
            PINNACLE, PINNACLE_BASE_COST, PINNACLE_COST_STEP, PINNACLE_PER_ITEM, PINNACLE_EXCLUDED,
            SILK_TOUCH_PINNACLE, SILK_TOUCH_PINNACLE_BLOCKS,
            BROKEN_FOR_ALL, PVP_ARMOR_WEAR, FEED_BOOKS, FEED_BOOKS_PERCENT, FEED_BOOKS_COMMON_PERCENT, PROGRESS_SOURCE,
            GOLD_LEVELS_FASTER, GOLD_LEVELING_SPEED, GILDED_UPGRADE, ITEM_HISTORY);

    private Settings() {
    }

    /** The setting with this key, or null. */
    public static Setting<?> byKey(String key) {
        return ALL.stream().filter(setting -> setting.key().equals(key)).findFirst().orElse(null);
    }
}
