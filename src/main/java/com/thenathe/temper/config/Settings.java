package com.thenathe.temper.config;

import com.thenathe.temper.durability.MendingMode;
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
    public static final Setting<Boolean> RANDOMIZED_LIBRARIANS = Setting.flag("randomized_librarians", true);

    public static final Setting<MendingMode> MENDING = Setting.mending("mending", MendingMode.KEEPS).onWorldLoad();
    /** Off: Unbreaking V ignores 80% of wear instead of all of it. */
    public static final Setting<Boolean> UNBREAKING_FIVE_NEVER_WEARS = Setting.flag("unbreaking_five_never_wears", true).onWorldLoad();

    public static final Setting<Boolean> SWORD_ENCHANTMENTS_ON_AXES = Setting.flag("sword_enchantments_on_axes", true);
    public static final Setting<Boolean> SWORD_ENCHANTMENTS_ON_TRIDENTS = Setting.flag("sword_enchantments_on_tridents", true);
    public static final Setting<Boolean> MENDING_WITH_INFINITY = Setting.flag("mending_with_infinity", true);

    public static final Setting<Boolean> MATERIAL_REPAIR = Setting.flag("material_repair", true);
    public static final Setting<Boolean> FREE_RENAMES = Setting.flag("free_renames", true);
    public static final Setting<List<RepairOverride>> REPAIR_OVERRIDES = Setting.repairs("repair_overrides");

    public static final Setting<Boolean> PINNACLE = Setting.flag("pinnacle", true).onWorldLoad();
    public static final Setting<Integer> PINNACLE_BASE_COST = Setting.number("pinnacle_base_cost", 30, 0, 1000);
    public static final Setting<Integer> PINNACLE_COST_STEP = Setting.number("pinnacle_cost_step", 5, 0, 1000);
    public static final Setting<Integer> PINNACLE_PER_ITEM = Setting.number("pinnacle_per_item", 1, 1, 64);
    /** Enchantments that a finished item may lack and that an upgrade never raises. */
    public static final Setting<List<Identifier>> PINNACLE_EXCLUDED = Setting.identifiers("pinnacle_excluded", List.of(
            Identifier.withDefaultNamespace("mending"),
            Identifier.withDefaultNamespace("thorns"),
            Identifier.withDefaultNamespace("fire_aspect"),
            Identifier.withDefaultNamespace("punch"),
            Identifier.withDefaultNamespace("knockback")));

    public static final List<Setting<?>> ALL = List.of(
            TABLE_REWORK, BOOKSHELF_PLACEMENT, DURABILITY_REWORK, LOOT_REWORK, NO_ANVIL_BOOKS, GUARANTEED_DROPS, RANDOMIZED_LIBRARIANS,
            MENDING, UNBREAKING_FIVE_NEVER_WEARS,
            SWORD_ENCHANTMENTS_ON_AXES, SWORD_ENCHANTMENTS_ON_TRIDENTS, MENDING_WITH_INFINITY,
            MATERIAL_REPAIR, FREE_RENAMES, REPAIR_OVERRIDES,
            PINNACLE, PINNACLE_BASE_COST, PINNACLE_COST_STEP, PINNACLE_PER_ITEM, PINNACLE_EXCLUDED);

    private Settings() {
    }

    /** The setting with this key, or null. */
    public static Setting<?> byKey(String key) {
        return ALL.stream().filter(setting -> setting.key().equals(key)).findFirst().orElse(null);
    }
}
