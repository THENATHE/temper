package com.thenathe.temper.enchantment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.SettingValues;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Each of Temper's own enchantments and each pinnacle behaviour has all the files it needs. */
class CustomEnchantmentDataTest {
    private static final List<String> CATEGORIES = List.of("temper/tags/enchantment/loot/common", "temper/tags/enchantment/loot/uncommon",
            "temper/tags/enchantment/loot/rare", "temper/tags/enchantment/loot/unique", "minecraft/tags/enchantment/curse");

    private static JsonObject read(String path) {
        try (InputStream file = CustomEnchantmentDataTest.class.getResourceAsStream(path)) {
            assertNotNull(file, path + " is missing");
            return JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException problem) {
            throw new AssertionError(problem);
        }
    }

    private static boolean isInTag(String tag, String id) {
        String path = "/data/" + tag + ".json";
        if (CustomEnchantmentDataTest.class.getResource(path) == null) {
            return false;
        }
        return read(path).getAsJsonArray("values").asList().stream().anyMatch(entry -> entry.isJsonPrimitive() && entry.getAsString().equals(id));
    }

    private static List<String> namesOf(List<Setting<?>> switches, String prefix) {
        return switches.stream().filter(setting -> setting != BehaviourPinnacles.AUTO_SMELT_FORTUNE).map(Setting::key).peek(key -> assertTrue(key.startsWith(prefix), key))
                .map(key -> key.substring(prefix.length())).toList();
    }

    @Test
    void everyEnchantmentHasItsFiles() {
        JsonObject language = read("/assets/temper/lang/en_us.json");
        for (String name : namesOf(CustomEnchantments.settings(), "enchantment.")) {
            JsonObject definition = read("/data/temper/enchantment/" + name + ".json");
            String nameKey = "enchantment.temper." + name;
            assertEquals(nameKey, definition.getAsJsonObject("description").get("translate").getAsString());
            assertTrue(language.has(nameKey), nameKey);
            assertTrue(language.has(nameKey + ".desc"), nameKey + ".desc");

            String id = "temper:" + name;
            assertEquals(1, CATEGORIES.stream().filter(category -> isInTag(category, id)).count(), id + " needs exactly one category");
            assertTrue(isInTag("minecraft/tags/enchantment/tooltip_order", id), id + " has no place in the tooltip order");
        }
    }

    @Test
    void whatIsAlwaysOnExistsAndIsNoCurse() {
        for (var entry : read("/data/temper/tags/enchantment/always_on.json").getAsJsonArray("values")) {
            String[] id = entry.getAsString().split(":");
            read("/data/" + id[0] + "/enchantment/" + id[1] + ".json");
            assertFalse(isInTag("minecraft/tags/enchantment/curse", entry.getAsString()), entry.getAsString());
        }
    }

    @Test
    void everyBehaviourIsDescribed() {
        JsonObject language = read("/assets/temper/lang/en_us.json");
        for (String name : namesOf(BehaviourPinnacles.settings(), "pinnacle.")) {
            assertTrue(language.has("temper.pinnacle." + name + ".desc"), name);
        }
        assertTrue(language.has("temper.pinnacle.auto_smelt.desc"));
    }

    @Test
    void theSwitchesAreSettingsAndStartOnButForAutoSmeltTwo() {
        for (List<Setting<?>> switches : List.of(CustomEnchantments.settings(), BehaviourPinnacles.settings())) {
            for (Setting<?> setting : switches) {
                assertEquals(setting, Settings.byKey(setting.key()));
                assertEquals(setting != BehaviourPinnacles.AUTO_SMELT_FORTUNE, SettingValues.DEFAULTS.get(setting), setting.key());
            }
        }
        Set<String> keys = new HashSet<>();
        Settings.ALL.forEach(setting -> assertTrue(keys.add(setting.key()), setting.key() + " is there twice"));
    }
}
