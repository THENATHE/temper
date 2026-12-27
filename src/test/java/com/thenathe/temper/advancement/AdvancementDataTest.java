package com.thenathe.temper.advancement;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.thenathe.temper.TestResources;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.SettingValues;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.durability.MendingMode;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class AdvancementDataTest {
    private static final Map<Identifier, JsonObject> ADVANCEMENTS = readAll();

    private static Map<Identifier, JsonObject> readAll() {
        Map<Identifier, JsonObject> all = new TreeMap<>();
        try (Stream<Path> files = Files.list(Path.of(AdvancementDataTest.class.getResource("/data/temper/advancement").toURI()))) {
            for (Path file : files.toList()) {
                String name = file.getFileName().toString().replace(".json", "");
                all.put(Identifier.fromNamespaceAndPath("temper", name), JsonParser.parseString(Files.readString(file)).getAsJsonObject());
            }
        } catch (IOException | URISyntaxException problem) {
            throw new AssertionError(problem);
        }
        return all;
    }

    @Test
    void allHangOnOneRootAndSaySomething() {
        JsonObject language = TestResources.language();
        ADVANCEMENTS.forEach((id, advancement) -> {
            for (String text : List.of("title", "description")) {
                String key = advancement.getAsJsonObject("display").getAsJsonObject(text).get("translate").getAsString();
                assertTrue(language.has(key), key);
            }
            boolean isRoot = id.getPath().equals("root");
            assertTrue(isRoot != advancement.has("parent"), id.toString());
            assertTrue(isRoot || ADVANCEMENTS.containsKey(Identifier.parse(advancement.get("parent").getAsString())), id.toString());
        });
    }

    /** The game can't show an advancement whose parent it doesn't show. */
    @Test
    void nothingIsLeftWithoutItsParent() {
        for (Setting<?> setting : Settings.ALL) {
            if (setting.defaultValue() instanceof Boolean) {
                for (boolean value : new boolean[] {true, false}) {
                    @SuppressWarnings("unchecked")
                    SettingValues values = SettingValues.DEFAULTS.with((Setting<Boolean>) setting, value);
                    ADVANCEMENTS.forEach((id, advancement) -> {
                        if (advancement.has("parent") && HiddenAdvancements.isReachable(id, values)) {
                            Identifier parent = Identifier.parse(advancement.get("parent").getAsString());
                            assertTrue(HiddenAdvancements.isReachable(parent, values), id + " with " + setting.key() + " " + value);
                        }
                    });
                }
            }
        }
    }

    @Test
    void whatIsSwitchedOffIsntReachable() {
        Identifier swap = Identifier.fromNamespaceAndPath("temper", "swap");
        assertTrue(HiddenAdvancements.isReachable(swap, SettingValues.DEFAULTS));
        assertFalse(HiddenAdvancements.isReachable(swap, SettingValues.DEFAULTS.with(Settings.SWAPPABLE_ENCHANTMENTS, false)));
        Identifier repair = Identifier.fromNamespaceAndPath("temper", "repair_broken");
        SettingValues vanilla = SettingValues.DEFAULTS.with(Settings.MENDING, MendingMode.VANILLA);
        assertFalse(HiddenAdvancements.isReachable(repair, vanilla));
        assertTrue(HiddenAdvancements.isReachable(repair, vanilla.with(Settings.BROKEN_FOR_ALL, true)));
    }
}
