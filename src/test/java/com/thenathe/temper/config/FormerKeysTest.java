package com.thenathe.temper.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Settings files, commands and messages that use a name from before 0.5.4. */
class FormerKeysTest {
    private static final Map<String, Setting<Boolean>> RENAMED = Map.of(
            "table_rework", Settings.PICK_AT_TABLE,
            "bookshelf_placement", Settings.DISTANT_SHELVES_COUNT,
            "durability_rework", Settings.UNBREAKING_UP_TO_FIVE,
            "loot_rework", Settings.ENCHANTMENTS_HAVE_PLACES,
            "no_anvil_books", Settings.ANVILS_REFUSE_BOOKS,
            "guaranteed_drops", Settings.SPECIAL_GEAR_ALWAYS_DROPS,
            "randomized_librarians", Settings.UNIDENTIFIED_BOOKS);

    private static JsonObject file(Map<String, Boolean> entries) {
        JsonObject json = new JsonObject();
        entries.forEach(json::addProperty);
        return json;
    }

    private static SettingValues read(JsonObject json) {
        List<String> problems = new ArrayList<>();
        SettingValues values = SettingValues.read(json, problems);
        assertEquals(List.of(), problems);
        return values;
    }

    @Test
    void aValueUnderAFormerNameCounts() {
        RENAMED.forEach((former, setting) -> {
            for (boolean value : new boolean[] {true, false}) {
                assertEquals(value, read(file(Map.of(former, value))).get(setting), former);
            }
        });
    }

    @Test
    void todaysNameWinsOverAFormerOne() {
        RENAMED.forEach((former, setting) -> {
            for (boolean value : new boolean[] {true, false}) {
                JsonObject formerFirst = new JsonObject();
                formerFirst.addProperty(former, !value);
                formerFirst.addProperty(setting.key(), value);
                JsonObject formerLast = new JsonObject();
                formerLast.addProperty(setting.key(), value);
                formerLast.addProperty(former, !value);
                for (JsonObject both : List.of(formerFirst, formerLast)) {
                    assertEquals(value, read(both).get(setting), former);
                    assertEquals(file(Map.of(setting.key(), value)), FormerKeys.renamed(both));
                }
            }
        });
    }

    @Test
    void onlyTheNamesChangeInAFile() {
        JsonObject json = JsonParser.parseString("""
                {"loot_rework": false, "from_the_future": [1], "mending": "off", "no_anvil_books": "typo"}""").getAsJsonObject();
        JsonObject expected = JsonParser.parseString("""
                {"enchantments_have_places": false, "from_the_future": [1], "mending": "off", "anvils_refuse_books": "typo"}""").getAsJsonObject();
        assertEquals(expected.toString(), FormerKeys.renamed(json).toString());
        assertEquals(expected.toString(), FormerKeys.renamed(expected).toString());
        assertFalse(FormerKeys.anyIn(expected));
    }

    @Test
    void aSettingIsFoundByEitherName() {
        RENAMED.forEach((former, setting) -> {
            assertSame(setting, Settings.byKey(former));
            assertSame(setting, Settings.byKey(setting.key()));
        });
    }
}
