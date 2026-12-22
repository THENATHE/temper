package com.thenathe.temper.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.thenathe.temper.durability.MendingMode;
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
        assertFalse(values.get(Settings.GUARANTEED_DROPS));
        assertTrue(values.get(Settings.RANDOMIZED_LIBRARIANS));
        assertTrue(values.get(Settings.TABLE_REWORK));
        assertEquals(MendingMode.KEEPS, values.get(Settings.MENDING));
        assertEquals(5, values.get(Settings.PINNACLE_EXCLUDED).size());
    }

    @Test
    void oneBadValueDoesntSpoilTheOthers() {
        List<String> problems = new ArrayList<>();
        SettingValues values = SettingValues.read(json("""
                {"mending": "sometimes", "pinnacle_base_cost": 12, "loot_rework": 1}"""), problems);
        assertEquals(2, problems.size());
        assertEquals(MendingMode.KEEPS, values.get(Settings.MENDING));
        assertEquals(12, values.get(Settings.PINNACLE_BASE_COST));
        assertTrue(values.get(Settings.LOOT_REWORK));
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
        assertThrows(JsonParseException.class, () -> Settings.PINNACLE_PER_ITEM.parse("0"));
        assertThrows(JsonParseException.class, () -> Settings.PINNACLE_PER_ITEM.parse("1.5"));
        assertThrows(JsonParseException.class, () -> Settings.PINNACLE.parse("maybe"));
    }
}
