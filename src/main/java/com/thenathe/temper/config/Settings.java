package com.thenathe.temper.config;

import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import com.thenathe.temper.leveling.ProgressSource;
import com.thenathe.temper.repair.RepairOverride;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;

/** Every setting Temper has, in the order the file lists them. The README describes each one for players. */
public final class Settings {
    public static final Setting<Boolean> PICK_AT_TABLE = Setting.flag("pick_at_table", true);
    public static final Setting<Boolean> DISTANT_SHELVES_COUNT = Setting.flag("distant_shelves_count", true);
    public static final Setting<Boolean> UNBREAKING_UP_TO_FIVE = Setting.flag("unbreaking_up_to_five", true).onWorldLoad();
    public static final Setting<Boolean> ENCHANTMENTS_HAVE_PLACES = Setting.flag("enchantments_have_places", true).onWorldLoad();
    public static final Setting<Boolean> ANVILS_REFUSE_BOOKS = Setting.flag("anvils_refuse_books", true);
    public static final Setting<Boolean> SPECIAL_GEAR_ALWAYS_DROPS = Setting.flag("special_gear_always_drops", false);
    /** Shows the progress bars to everyone, whatever they chose themselves. */
    public static final Setting<Boolean> ALWAYS_SHOW_PROGRESS = Setting.flag("always_show_progress", true);
    public static final Setting<Boolean> UNIDENTIFIED_BOOKS = Setting.flag("unidentified_books", true);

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
    /** Tipped and spectral arrows still have to be carried. */
    public static final Setting<Boolean> INFINITY_NEEDS_NO_ARROW = Setting.flag("infinity_needs_no_arrow", true);

    /** An item can hold enchantments that exclude each other, with all but one of them at rest. */
    public static final Setting<Boolean> SWAPPABLE_ENCHANTMENTS = Setting.flag("swappable_enchantments", true);

    /** Players can switch any enchantment but a curse off and on again. It works without the setting above. */
    public static final Setting<Boolean> DISABLE_ENCHANTMENTS = Setting.flag("disable_enchantments", true);

    public static final Setting<Boolean> MATERIAL_REPAIR = Setting.flag("material_repair", true);
    public static final Setting<Boolean> FREE_RENAMES = Setting.flag("free_renames", true);
    public static final Setting<List<RepairOverride>> REPAIR_OVERRIDES = Setting.repairs("repair_overrides");

    /** An item and netherite scrap, for free in a grindstone and for levels in an anvil. */
    public static final Setting<Boolean> SCRAP_CLEARS_COST = Setting.flag("scrap_clears_cost", true);
    public static final Setting<Integer> SCRAP_ANVIL_COST = Setting.number("scrap_anvil_cost", 1, 0, 39);
    /** A cursed item and an amethyst shard in a grindstone, or a shard used on one for armour that can't come off. */
    public static final Setting<Boolean> CURSE_CLEANSER = Setting.flag("curse_cleanser", true);

    public static final Setting<Boolean> PINNACLE = Setting.flag("pinnacle", true).onWorldLoad();
    public static final Setting<Integer> PINNACLE_BASE_COST = Setting.number("pinnacle_base_cost", 30, 0, 1000);
    public static final Setting<Integer> PINNACLE_COST_STEP = Setting.number("pinnacle_cost_step", 5, 0, 1000);
    /** 0 for as many as the item has enchantments that can go up. */
    public static final Setting<Integer> PINNACLE_PER_ITEM = Setting.number("pinnacle_per_item", 0, 0, 64);
    /** Enchantments that a finished item may lack and that an upgrade never raises. */
    public static final Setting<List<Identifier>> PINNACLE_EXCLUDED = Setting.identifiers("pinnacle_excluded", List.of(
            Identifier.withDefaultNamespace("mending"),
            Identifier.withDefaultNamespace("thorns"),
            Identifier.withDefaultNamespace("fire_aspect"),
            Identifier.withDefaultNamespace("punch"),
            Identifier.withDefaultNamespace("knockback"),
            Identifier.withDefaultNamespace("frost_walker")));
    /** Off, boots may lack Soul Speed. It then still has to be at its maximum if it is there, and can be raised. */
    public static final Setting<Boolean> PINNACLE_REQUIRES_SOUL_SPEED = Setting.flag("pinnacle_requires_soul_speed", true);

    public static final Setting<Boolean> SILK_TOUCH_PINNACLE = Setting.flag("silk_touch_pinnacle", true);
    /** What Silk Touch II picks up. */
    public static final Setting<List<String>> SILK_TOUCH_PINNACLE_BLOCKS = Setting.names("silk_touch_pinnacle_blocks", List.of(
            "minecraft:budding_amethyst", "minecraft:spawner", "minecraft:farmland", "minecraft:dirt_path"));

    /** The share of Fortune's extra drops that Auto-Smelt II gives. Its switch is defined with the other behaviours. */
    public static final Setting<Integer> AUTO_SMELT_FORTUNE_PERCENT = Setting.number("auto_smelt_fortune_percent", 50, 0, 100);

    /** How far any smash attack counts as having fallen, at least, once Density has its pinnacle. */
    public static final Setting<Double> PINNACLE_DENSITY_FLOOR = Setting.decimal("pinnacle_density_floor", 4.0, 0, 100);
    /** How often an axe with Beheading takes a head. */
    public static final Setting<Integer> PINNACLE_BEHEADING_PERCENT = Setting.number("pinnacle_beheading_percent", 5, 0, 100);

    /** Fire Protection V: how long lava doesn't hurt, and how long after that until it works again. */
    public static final Setting<Integer> FIRE_PROTECTION_LAVA_SECONDS = Setting.number("fire_protection_lava_seconds", 5, 1, 60);
    public static final Setting<Integer> FIRE_PROTECTION_LAVA_COOLDOWN = Setting.number("fire_protection_lava_cooldown", 60, 0, 3600);
    /** Frost Walker III: how long the crust on lava stays solid behind its wearer. */
    public static final Setting<Integer> FROST_WALKER_CRUST_SECONDS = Setting.number("frost_walker_crust_seconds", 4, 1, 60);

    public static final Setting<Boolean> SWIFTNESS_ON_ELYTRA = Setting.flag("swiftness_on_elytra", true);
    /** Harnesses count as armour. */
    public static final Setting<Boolean> SWIFTNESS_ON_ANIMAL_ARMOR = Setting.flag("swiftness_on_animal_armor", true);

    /** Every curse brings something with it, and Temper's own are there. Off: only the game's two, as the game has them. */
    public static final Setting<Boolean> CURSED_BARGAINS = Setting.flag("cursed_bargains", true);
    public static final Setting<Boolean> CURSED_NAMES_RED = Setting.flag("cursed_names_red", true);
    /** For items that have every pinnacle upgrade they can take. */
    public static final Setting<Boolean> PINNACLE_NAMES_RAINBOW = Setting.flag("pinnacle_names_rainbow", true);
    /** Chance that the best found gear has higher levels and a curse. */
    public static final Setting<Integer> CURSED_LOOT_PERCENT = Setting.number("cursed_loot_percent", 20, 0, 100);
    /** What an enchantment costs at the table when a curse comes with it. */
    public static final Setting<Integer> CURSED_PRICE_PERCENT = Setting.number("cursed_price_percent", 50, 0, 100);
    /** Whether the table also sells a curse by itself, of the player's choice. Needs {@link #CURSED_BARGAINS}. */
    public static final Setting<Boolean> CURSE_PURCHASE = Setting.flag("curse_purchase", true);
    public static final Setting<Integer> CURSE_PRICE_LEVELS = Setting.number("curse_price_levels", 10, 0, 1000);
    public static final Setting<Integer> CURSE_VANISHING_PROGRESS_PERCENT = Setting.number("curse_vanishing_progress_percent", 25, 0, 1000);
    public static final Setting<Integer> CURSE_WEIGHT_SLOWDOWN_PERCENT = Setting.number("curse_weight_slowdown_percent", 5, 0, 25);
    public static final Setting<Integer> CURSE_WEIGHT_KNOCKBACK_PERCENT = Setting.number("curse_weight_knockback_percent", 15, 0, 100);
    public static final Setting<Integer> CURSE_HUNGER_MINING_PERCENT = Setting.number("curse_hunger_mining_percent", 25, 0, 1000);
    /** Exhaustion for each use that wears the tool. The game takes a point of food for every 4. */
    public static final Setting<Double> CURSE_HUNGER_EXHAUSTION = Setting.decimal("curse_hunger_exhaustion", 0.1, 0, 40);
    public static final Setting<Integer> CURSE_RECKLESSNESS_PERCENT = Setting.number("curse_recklessness_percent", 25, 0, 1000);
    public static final Setting<Integer> CURSE_VAMPIRIC_HEALTH = Setting.number("curse_vampiric_health", 4, 0, 19);
    public static final Setting<Integer> CURSE_VAMPIRIC_HEAL_PERCENT = Setting.number("curse_vampiric_heal_percent", 25, 0, 100);

    /** Enchanted books in the shelves of new structures. */
    public static final Setting<Boolean> STRUCTURE_SHELF_BOOKS = Setting.flag("structure_shelf_books", true);
    /** The chance for each shelf that can be reached. */
    public static final Setting<Double> STRUCTURE_SHELF_BOOKS_PERCENT = Setting.decimal("structure_shelf_books_percent", 1.0, 0, 100);
    public static final Setting<Boolean> END_CITY_TEMPLATES = Setting.flag("end_city_templates", true).onWorldLoad();
    public static final Setting<Boolean> WANDERING_TRADER_BOOKS = Setting.flag("wandering_trader_books", true);
    public static final Setting<Boolean> MASTER_VILLAGER_BOOKS = Setting.flag("master_villager_books", true);

    /** Item types: enchantments and behaviour that the game keeps to other items. */
    public static final Setting<Boolean> SWORD_ENCHANTMENTS_ON_MACES = Setting.flag("sword_enchantments_on_maces", true);
    public static final Setting<Boolean> SWORD_ENCHANTMENTS_ON_SPEARS = Setting.flag("sword_enchantments_on_spears", true);
    /** Only the name shown to players changes; the enchantment stays Sharpness. */
    public static final Setting<Boolean> BLUNTED_MACES = Setting.flag("blunted_maces", true);
    public static final Setting<Boolean> SHARED_RANGED_ENCHANTMENTS = Setting.flag("shared_ranged_enchantments", true);
    public static final Setting<Boolean> ANIMAL_ARMOR_ENCHANTMENTS = Setting.flag("animal_armor_enchantments", true).onWorldLoad();
    /** Wolf armour then protects like horse armour, because armour that takes whole hits and never wears would make wolves immortal. */
    public static final Setting<Boolean> WOLF_ARMOR_NEVER_WEARS = Setting.flag("wolf_armor_never_wears", true);
    public static final Setting<Boolean> FEATHER_FALLING_SPARES_FARMLAND = Setting.flag("feather_falling_spares_farmland", true);
    public static final Setting<Boolean> LOYALTY_RETURNS_FROM_VOID = Setting.flag("loyalty_returns_from_void", true);
    public static final Setting<Boolean> LOYALTY_RETURNS_TO_SLOT = Setting.flag("loyalty_returns_to_slot", true);
    public static final Setting<Boolean> IMPALING_HURTS_WET_TARGETS = Setting.flag("impaling_hurts_wet_targets", true);

    /** Whether an anvil refuses work that costs 40 levels or more, as in the unmodded game. */
    public static final Setting<Boolean> TOO_EXPENSIVE = Setting.flag("too_expensive", false);
    /** Combining costs by what the finished item has on it, and leaves no trace for the next time. */
    public static final Setting<Boolean> PRICE_BY_RESULT = Setting.flag("price_by_result", false);
    public static final Setting<Boolean> ANVIL_BLOCK_REPAIR = Setting.flag("anvil_block_repair", true);
    public static final Setting<Boolean> FIELD_REPAIR_KIT = Setting.flag("field_repair_kit", true);
    /** What a piece of material restores with the kit, as a share of what it does in an anvil. */
    public static final Setting<Integer> FIELD_REPAIR_PERCENT = Setting.number("field_repair_percent", 50, 1, 100);
    public static final Setting<Boolean> MENDING_FROM_MATERIAL = Setting.flag("mending_from_material", false);
    public static final Setting<Boolean> CLICK_TO_MEND = Setting.flag("click_to_mend", true);
    public static final Setting<Boolean> TRANSFER_ENCHANTMENTS = Setting.flag("transfer_enchantments", true);
    /** Of what the levels would add to the price of combining two items. */
    public static final Setting<Integer> TRANSFER_PRICE_PERCENT = Setting.number("transfer_price_percent", 100, 0, 1000);
    public static final Setting<Boolean> SALVAGE = Setting.flag("salvage", true);
    /** The share of its material that an item without a scratch gives back. */
    public static final Setting<Integer> SALVAGE_PERCENT = Setting.number("salvage_percent", 50, 0, 100);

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
    public static final Setting<ProgressSource> PROGRESS_SOURCE = Setting.choice("progress_source", ProgressSource.class, ProgressSource.BOTH);
    public static final Setting<Boolean> GOLD_LEVELS_FASTER = Setting.flag("gold_levels_faster", true);
    /** How many times as fast as other gear. */
    public static final Setting<Integer> GOLD_LEVELING_SPEED = Setting.number("gold_leveling_speed", 2, 1, 100);
    /** How many points a level takes, as a share of the usual number. */
    public static final Setting<Integer> LEVELING_COST_PERCENT = Setting.number("leveling_cost_percent", 100, 10, 1000);
    public static final Setting<Boolean> GILDED_UPGRADE = Setting.flag("gilded_upgrade", true).onWorldLoad();
    public static final Setting<Boolean> ITEM_HISTORY = Setting.flag("item_history", true);

    private static final List<Setting<?>> GENERAL = List.of(
            PICK_AT_TABLE, DISTANT_SHELVES_COUNT, UNBREAKING_UP_TO_FIVE, ENCHANTMENTS_HAVE_PLACES, ANVILS_REFUSE_BOOKS, SPECIAL_GEAR_ALWAYS_DROPS, UNIDENTIFIED_BOOKS,
            ALWAYS_SHOW_PROGRESS, MENDING, MENDING_GROWTH_REPAIRS, UNBREAKING_FIVE_NEVER_WEARS,
            MENDING_PERKS, MENDING_PERK_EXPERIENCE_PERCENT, MENDING_PERK_LOOTING_PERCENT, MENDING_PERK_FORTUNE_PERCENT,
            MENDING_PERK_NO_DESPAWN, MENDING_PERK_LAVA_PROOF,
            SWORD_ENCHANTMENTS_ON_AXES, SWORD_ENCHANTMENTS_ON_TRIDENTS, MENDING_WITH_INFINITY, INFINITY_NEEDS_NO_ARROW, SWAPPABLE_ENCHANTMENTS,
            MATERIAL_REPAIR, FREE_RENAMES, REPAIR_OVERRIDES, SCRAP_CLEARS_COST, SCRAP_ANVIL_COST, CURSE_CLEANSER,
            PINNACLE, PINNACLE_BASE_COST, PINNACLE_COST_STEP, PINNACLE_PER_ITEM, PINNACLE_EXCLUDED, PINNACLE_REQUIRES_SOUL_SPEED,
            SILK_TOUCH_PINNACLE, SILK_TOUCH_PINNACLE_BLOCKS,
            PINNACLE_DENSITY_FLOOR, PINNACLE_BEHEADING_PERCENT, AUTO_SMELT_FORTUNE_PERCENT,
            FIRE_PROTECTION_LAVA_SECONDS, FIRE_PROTECTION_LAVA_COOLDOWN, FROST_WALKER_CRUST_SECONDS,
            SWIFTNESS_ON_ELYTRA, SWIFTNESS_ON_ANIMAL_ARMOR,
            LEVELING_COST_PERCENT,
            CURSED_BARGAINS, CURSED_NAMES_RED, CURSED_LOOT_PERCENT, CURSED_PRICE_PERCENT, CURSE_PURCHASE, CURSE_PRICE_LEVELS,
            CURSE_VANISHING_PROGRESS_PERCENT,
            CURSE_WEIGHT_SLOWDOWN_PERCENT, CURSE_WEIGHT_KNOCKBACK_PERCENT, CURSE_HUNGER_MINING_PERCENT, CURSE_HUNGER_EXHAUSTION,
            CURSE_RECKLESSNESS_PERCENT, CURSE_VAMPIRIC_HEALTH, CURSE_VAMPIRIC_HEAL_PERCENT,
            STRUCTURE_SHELF_BOOKS, STRUCTURE_SHELF_BOOKS_PERCENT, END_CITY_TEMPLATES, WANDERING_TRADER_BOOKS, MASTER_VILLAGER_BOOKS,
            SWORD_ENCHANTMENTS_ON_MACES, SWORD_ENCHANTMENTS_ON_SPEARS, BLUNTED_MACES, SHARED_RANGED_ENCHANTMENTS, ANIMAL_ARMOR_ENCHANTMENTS,
            FEATHER_FALLING_SPARES_FARMLAND, LOYALTY_RETURNS_FROM_VOID, LOYALTY_RETURNS_TO_SLOT, IMPALING_HURTS_WET_TARGETS,
            WOLF_ARMOR_NEVER_WEARS,
            TOO_EXPENSIVE, PRICE_BY_RESULT, ANVIL_BLOCK_REPAIR, FIELD_REPAIR_KIT, FIELD_REPAIR_PERCENT, MENDING_FROM_MATERIAL, CLICK_TO_MEND,
            TRANSFER_ENCHANTMENTS, TRANSFER_PRICE_PERCENT, SALVAGE, SALVAGE_PERCENT,
            BROKEN_FOR_ALL, PVP_ARMOR_WEAR, FEED_BOOKS, FEED_BOOKS_PERCENT, FEED_BOOKS_COMMON_PERCENT, PROGRESS_SOURCE,
            GOLD_LEVELS_FASTER, GOLD_LEVELING_SPEED, GILDED_UPGRADE, ITEM_HISTORY, DISABLE_ENCHANTMENTS,
            PINNACLE_NAMES_RAINBOW);

    /** With the switches of Temper's own enchantments and of the pinnacle behaviours, which are defined where those are. */
    public static final List<Setting<?>> ALL = Stream.of(GENERAL, CustomEnchantments.settings(), BehaviourPinnacles.settings())
            .flatMap(List::stream).toList();

    private Settings() {
    }

    /** The setting with this key, which may be one it had in an earlier version, or null. */
    public static Setting<?> byKey(String key) {
        String current = FormerKeys.current(key);
        return ALL.stream().filter(setting -> setting.key().equals(current)).findFirst().orElse(null);
    }
}
