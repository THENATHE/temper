package com.thenathe.temper.client;

import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** Where each of the world's settings stands on the settings screen. */
enum SettingPages {
    TABLE(
            group("table", Settings.PICK_AT_TABLE, Settings.DISTANT_SHELVES_COUNT),
            group("books", Settings.ANVILS_REFUSE_BOOKS, Settings.FEED_BOOKS, Settings.FEED_BOOKS_PERCENT, Settings.FEED_BOOKS_COMMON_PERCENT),
            group("moving", Settings.TRANSFER_ENCHANTMENTS, Settings.TRANSFER_PRICE_PERCENT)),
    LEVELLING(
            group("progress", Settings.PROGRESS_SOURCE, Settings.LEVELING_COST_PERCENT, Settings.ALWAYS_SHOW_PROGRESS, Settings.ITEM_HISTORY),
            group("gold", Settings.GOLD_LEVELS_FASTER, Settings.GOLD_LEVELING_SPEED, Settings.GILDED_UPGRADE),
            group("swapping", Settings.SWAPPABLE_ENCHANTMENTS, Settings.DISABLE_ENCHANTMENTS)),
    DURABILITY(
            group("unbreaking", Settings.UNBREAKING_UP_TO_FIVE, Settings.UNBREAKING_FIVE_NEVER_WEARS, Settings.PVP_ARMOR_WEAR),
            group("mending", Settings.MENDING, Settings.MENDING_GROWTH_REPAIRS, Settings.CLICK_TO_MEND, Settings.MENDING_FROM_MATERIAL,
                    Settings.BROKEN_FOR_ALL),
            folded("perks", Settings.MENDING_PERKS, Settings.MENDING_PERK_EXPERIENCE_PERCENT, Settings.MENDING_PERK_LOOTING_PERCENT,
                    Settings.MENDING_PERK_FORTUNE_PERCENT, Settings.MENDING_PERK_NO_DESPAWN, Settings.MENDING_PERK_LAVA_PROOF)),
    REPAIR(
            group("anvil", Settings.MATERIAL_REPAIR, Settings.FREE_RENAMES, Settings.TOO_EXPENSIVE, Settings.PRICE_BY_RESULT,
                    Settings.SCRAP_CLEARS_COST, Settings.SCRAP_ANVIL_COST, Settings.ANVIL_BLOCK_REPAIR),
            group("kit", Settings.FIELD_REPAIR_KIT, Settings.FIELD_REPAIR_PERCENT),
            group("salvage", Settings.SALVAGE, Settings.SALVAGE_PERCENT),
            folded("repair_rules", Settings.REPAIR_OVERRIDES)),
    PINNACLE(
            group("upgrades", Settings.PINNACLE, Settings.PINNACLE_BASE_COST, Settings.PINNACLE_COST_STEP, Settings.PINNACLE_PER_ITEM,
                    Settings.PINNACLE_EXCLUDED, Settings.PINNACLE_REQUIRES_SOUL_SPEED, Settings.PINNACLE_NAMES_RAINBOW),
            group("silk_touch", Settings.SILK_TOUCH_PINNACLE, Settings.SILK_TOUCH_PINNACLE_BLOCKS)),
    BEHAVIOURS(
            named("weapons", "pinnacle.", "butcher", "beheading", "bane_of_arthropods", "sweeping_edge", "fire_aspect", "knockback", "looting",
                    "density", "breach", "channeling", "riptide", "loyalty"),
            named("ranged", "pinnacle.", "infinity", "flame", "punch", "multishot", "quick_charge", "piercing"),
            named("armor", "pinnacle.", "fire_protection", "blast_protection", "projectile_protection", "feather_falling", "respiration",
                    "aqua_affinity", "depth_strider", "frost_walker", "soul_speed", "swift_sneak", "thorns"),
            named("tools", "pinnacle.", "efficiency", "lure", "luck_of_the_sea"),
            group("auto_smelt", BehaviourPinnacles.AUTO_SMELT_FORTUNE, Settings.AUTO_SMELT_FORTUNE_PERCENT),
            folded("numbers", Settings.PINNACLE_BEHEADING_PERCENT, Settings.PINNACLE_DENSITY_FLOOR, Settings.FIRE_PROTECTION_LAVA_SECONDS,
                    Settings.FIRE_PROTECTION_LAVA_COOLDOWN, Settings.FROST_WALKER_CRUST_SECONDS)),
    ENCHANTMENTS(
            named("tools", "enchantment.", "replanting", "auto_smelt"),
            named("weapons", "enchantment.", "frost", "cleaving"),
            named("shields", "enchantment.", "reflect", "spikes", "brace"),
            named("fishing", "enchantment.", "double_catch", "long_cast", "sear"),
            named("wings", "enchantment.", "cushion", "swiftness"),
            group("swiftness", Settings.SWIFTNESS_ON_ELYTRA, Settings.SWIFTNESS_ON_ANIMAL_ARMOR)),
    CURSES(
            group("bargains", Settings.CURSED_BARGAINS, Settings.CURSED_PRICE_PERCENT, Settings.CURSE_PURCHASE, Settings.CURSE_PRICE_LEVELS,
                    Settings.CURSED_LOOT_PERCENT, Settings.CURSED_NAMES_RED, Settings.CURSE_CLEANSER),
            named("curses", "enchantment.", "brittle", "weight", "hunger", "recklessness", "refusal", "vampiric"),
            folded("numbers", Settings.CURSE_VANISHING_PROGRESS_PERCENT, Settings.CURSE_WEIGHT_SLOWDOWN_PERCENT,
                    Settings.CURSE_WEIGHT_KNOCKBACK_PERCENT, Settings.CURSE_HUNGER_MINING_PERCENT, Settings.CURSE_HUNGER_EXHAUSTION,
                    Settings.CURSE_RECKLESSNESS_PERCENT, Settings.CURSE_VAMPIRIC_HEALTH, Settings.CURSE_VAMPIRIC_HEAL_PERCENT)),
    ITEMS(
            group("weapons", Settings.SWORD_ENCHANTMENTS_ON_AXES, Settings.SWORD_ENCHANTMENTS_ON_SPEARS, Settings.SWORD_ENCHANTMENTS_ON_TRIDENTS,
                    Settings.SWORD_ENCHANTMENTS_ON_MACES, Settings.BLUNTED_MACES),
            group("ranged", Settings.SHARED_RANGED_ENCHANTMENTS, Settings.MENDING_WITH_INFINITY, Settings.INFINITY_NEEDS_NO_ARROW),
            group("tridents", Settings.LOYALTY_RETURNS_FROM_VOID, Settings.LOYALTY_RETURNS_TO_SLOT, Settings.IMPALING_HURTS_WET_TARGETS),
            group("armor", Settings.ANIMAL_ARMOR_ENCHANTMENTS, Settings.WOLF_ARMOR_NEVER_WEARS, Settings.FEATHER_FALLING_SPARES_FARMLAND)),
    LOOT(
            group("loot", Settings.ENCHANTMENTS_HAVE_PLACES, Settings.SPECIAL_GEAR_ALWAYS_DROPS, Settings.STRUCTURE_SHELF_BOOKS, Settings.STRUCTURE_SHELF_BOOKS_PERCENT,
                    Settings.END_CITY_TEMPLATES),
            group("trading", Settings.UNIDENTIFIED_BOOKS, Settings.MASTER_VILLAGER_BOOKS, Settings.WANDERING_TRADER_BOOKS));

    /**
     * @param name the translation key of its caption
     * @param folded for what most players never touch
     */
    record Group(String name, boolean folded, List<Setting<?>> settings) {
    }

    private final List<Group> groups;

    SettingPages(Group... groups) {
        this.groups = List.of(groups);
    }

    List<Group> groups() {
        return groups;
    }

    Stream<Setting<?>> settings() {
        return groups.stream().flatMap(group -> group.settings().stream());
    }

    private static Group group(String name, Setting<?>... settings) {
        return new Group(name, false, List.of(settings));
    }

    private static Group folded(String name, Setting<?>... settings) {
        return new Group(name, true, List.of(settings));
    }

    /** Switches that are defined along with what they switch, and have the same beginning. */
    private static Group named(String name, String prefix, String... switches) {
        return new Group(name, false, Arrays.stream(switches).<Setting<?>>map(key -> Objects.requireNonNull(Settings.byKey(prefix + key), key)).toList());
    }
}
