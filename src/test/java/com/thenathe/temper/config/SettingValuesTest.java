package com.thenathe.temper.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.leveling.ProgressSource;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SettingValuesTest {
    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @Test
    void anEmptyFileGivesTheDefaults() {
        List<String> problems = new ArrayList<>();
        SettingValues values = SettingValues.read(new JsonObject(), problems);
        assertTrue(problems.isEmpty());
        assertFalse(values.get(Settings.SPECIAL_GEAR_ALWAYS_DROPS));
        assertTrue(values.get(Settings.UNIDENTIFIED_BOOKS));
        assertTrue(values.get(Settings.PICK_AT_TABLE));
        assertEquals(MendingMode.KEEPS, values.get(Settings.MENDING));
        assertEquals(6, values.get(Settings.PINNACLE_EXCLUDED).size());
    }

    @Test
    void aCurseCostsTenLevelsUnlessSetOtherwise() {
        assertTrue(SettingValues.DEFAULTS.get(Settings.CURSE_PURCHASE));
        assertEquals(10, SettingValues.DEFAULTS.get(Settings.CURSE_PRICE_LEVELS));
        List<String> problems = new ArrayList<>();
        assertEquals(0, SettingValues.read(json("{\"curse_price_levels\": 0}"), problems).get(Settings.CURSE_PRICE_LEVELS));
        assertTrue(problems.isEmpty());
        SettingValues.read(json("{\"curse_price_levels\": -1}"), problems);
        assertEquals(1, problems.size());
    }

    @Test
    void oneBadValueDoesntSpoilTheOthers() {
        List<String> problems = new ArrayList<>();
        SettingValues values = SettingValues.read(json("""
                {"mending": "sometimes", "pinnacle_base_cost": 12, "enchantments_have_places": 1}"""), problems);
        assertEquals(2, problems.size());
        assertEquals(MendingMode.KEEPS, values.get(Settings.MENDING));
        assertEquals(12, values.get(Settings.PINNACLE_BASE_COST));
        assertTrue(values.get(Settings.ENCHANTMENTS_HAVE_PLACES));
    }

    @Test
    void aFileFromBeforeTheFoundBooksGetsThemSwitchedOn() {
        List<String> problems = new ArrayList<>();
        SettingValues values = SettingValues.read(json("{\"randomized_librarians\": false}"), problems);
        assertTrue(problems.isEmpty());
        assertFalse(values.get(Settings.UNIDENTIFIED_BOOKS));
        assertEquals(1.0, values.get(Settings.STRUCTURE_SHELF_BOOKS_PERCENT));
        for (Setting<Boolean> added : List.of(Settings.STRUCTURE_SHELF_BOOKS, Settings.END_CITY_TEMPLATES, Settings.WANDERING_TRADER_BOOKS,
                Settings.MASTER_VILLAGER_BOOKS)) {
            assertTrue(values.get(added), added.key());
        }
    }

    @Test
    void brokenForAllNeedsAMendingModeThatLeavesItRoom() {
        for (MendingMode mode : MendingMode.values()) {
            List<String> problems = new ArrayList<>();
            SettingValues values = SettingValues.read(json("{\"broken_for_all\": true, \"mending\": \"" + mode.key() + "\"}"), problems);
            boolean fits = mode == MendingMode.VANILLA || mode == MendingMode.OFF;
            assertEquals(fits, values.get(Settings.BROKEN_FOR_ALL), mode.key());
            assertEquals(fits ? 0 : 1, problems.size(), mode.key());
            assertEquals(mode, values.get(Settings.MENDING));
        }
    }

    @Test
    void aChoiceIsReadByName() {
        List<String> problems = new ArrayList<>();
        assertEquals(ProgressSource.DEEDS, SettingValues.read(json("{\"progress_source\": \"deeds\"}"), problems).get(Settings.PROGRESS_SOURCE));
        assertTrue(problems.isEmpty());
        assertEquals(ProgressSource.BOTH, SettingValues.read(json("{\"progress_source\": \"luck\"}"), problems).get(Settings.PROGRESS_SOURCE));
        assertEquals(1, problems.size());
        assertEquals("both", Settings.PROGRESS_SOURCE.describe(ProgressSource.BOTH));
    }

    @Test
    void unknownEntriesAreKeptWhenSaving() {
        JsonObject written = SettingValues.DEFAULTS.with(Settings.MENDING, MendingMode.OFF).writeInto(json("{\"from_the_future\": [1, 2]}"));
        assertEquals("[1,2]", written.get("from_the_future").toString());
        assertEquals("off", written.get("mending").getAsString());
        assertEquals(Settings.ALL.size() + 1, written.size());
    }

    @Test
    void everySettingSurvivesBeingWrittenAndRead() {
        SettingValues changed = SettingValues.DEFAULTS.with(Settings.PINNACLE_PER_ITEM, 3).with(Settings.PINNACLE_EXCLUDED, List.of());
        List<String> problems = new ArrayList<>();
        SettingValues read = SettingValues.read(changed.writeInto(new JsonObject()), problems);
        assertTrue(problems.isEmpty());
        for (Setting<?> setting : Settings.ALL) {
            assertEquals(changed.get(setting), read.get(setting), setting.key());
        }
    }

    @Test
    void settingsReadWhileAWorldLoadsWait() {
        SettingValues wanted = SettingValues.DEFAULTS.with(Settings.MENDING, MendingMode.OFF).with(Settings.FREE_RENAMES, false);
        SettingValues running = wanted.keepingLoadedFrom(SettingValues.DEFAULTS);
        assertEquals(MendingMode.KEEPS, running.get(Settings.MENDING));
        assertFalse(running.get(Settings.FREE_RENAMES));
    }

    @Test
    void theCommandTakesBareWordsAndJson() {
        assertEquals(MendingMode.OFF, Settings.MENDING.parse("off"));
        assertEquals(false, Settings.PINNACLE.parse("false"));
        assertEquals(1, Settings.PINNACLE_EXCLUDED.parse("[\"minecraft:punch\"]").size());
        assertThrows(JsonParseException.class, () -> Settings.PINNACLE_PER_ITEM.parse("-1"));
        assertThrows(JsonParseException.class, () -> Settings.PINNACLE_PER_ITEM.parse("1.5"));
        assertThrows(JsonParseException.class, () -> Settings.PINNACLE.parse("maybe"));
        assertEquals(0, Settings.PINNACLE_PER_ITEM.parse("0"));
        assertEquals(0.5, Settings.MENDING_GROWTH_REPAIRS.parse("0.5"));
        assertThrows(JsonParseException.class, () -> Settings.MENDING_GROWTH_REPAIRS.parse("0"));
        assertThrows(JsonParseException.class, () -> Settings.MENDING_PERK_LOOTING_PERCENT.parse("101"));
        assertThrows(JsonParseException.class, () -> Settings.SILK_TOUCH_PINNACLE_BLOCKS.parse("[\"Not A Block\"]"));
    }

    /** A file as version 0.1.0 wrote it, with every value changed from its default. What it never knew starts as it does for everyone. */
    @Test
    void aFileFromTheFirstVersionKeepsItsValues() {
        List<String> problems = new ArrayList<>();
        JsonObject file = json("""
                {
                  "table_rework": false, "bookshelf_placement": false, "durability_rework": false, "loot_rework": false,
                  "no_anvil_books": false, "guaranteed_drops": true, "randomized_librarians": false, "mending": "vanilla",
                  "unbreaking_five_never_wears": false, "sword_enchantments_on_axes": false, "sword_enchantments_on_tridents": false,
                  "mending_with_infinity": false, "material_repair": false, "free_renames": false,
                  "repair_overrides": [{"item": "minecraft:mace", "material": "minecraft:breeze_rod", "units": 2}],
                  "pinnacle": false, "pinnacle_base_cost": 7, "pinnacle_cost_step": 8, "pinnacle_per_item": 9, "pinnacle_excluded": []
                }""");
        SettingValues values = SettingValues.read(file, problems);
        assertEquals(List.of(), problems);
        JsonObject written = values.writeInto(file.deepCopy());
        for (String key : file.keySet()) {
            assertEquals(file.get(key), written.get(FormerKeys.current(key)), key);
        }
        assertTrue(values.get(Settings.SWAPPABLE_ENCHANTMENTS));
        assertTrue(values.get(Settings.ALWAYS_SHOW_PROGRESS));
        assertTrue(values.get(Settings.SILK_TOUCH_PINNACLE));
        assertFalse(values.get(Settings.MENDING_PERKS));
        assertEquals(1.0, values.get(Settings.MENDING_GROWTH_REPAIRS));
    }

    @Test
    void aBadEntryInAListIsLeftOutAndNamed() {
        List<String> problems = new ArrayList<>();
        SettingValues values = SettingValues.read(json("""
                {"repair_overrides": [{"item": "minecraft:mace", "material": "minecraft:stick", "units": 900},
                 {"item": "minecraft:bow", "material": "minecraft:string", "units": 3}]}"""), problems);
        assertEquals(1, values.get(Settings.REPAIR_OVERRIDES).size());
        assertEquals(1, problems.size());
        assertTrue(problems.getFirst().startsWith("repair_overrides"), problems.getFirst());
    }
}
