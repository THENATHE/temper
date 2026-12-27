package com.thenathe.temper.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.thenathe.temper.TestResources;
import com.thenathe.temper.config.Setting;
import com.thenathe.temper.config.Settings;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class SettingPagesTest {
    /** About what fits below the list in a small window. */
    private static final int LONGEST_DESCRIPTION = 160;

    private static final JsonObject LANGUAGE = TestResources.language();

    private static void assertSaid(String key) {
        assertTrue(LANGUAGE.has(key), key);
    }

    @Test
    void everySettingIsOnOnePage() {
        List<Setting<?>> shown = Arrays.stream(SettingPages.values()).flatMap(SettingPages::settings).toList();
        assertEquals(new HashSet<>(Settings.ALL), new HashSet<>(shown));
        assertEquals(Settings.ALL.size(), shown.size());
    }

    @Test
    void everySettingIsExplained() {
        for (Setting<?> setting : Settings.ALL) {
            assertSaid(SettingWords.label(setting));
            String description = SettingWords.description(setting);
            assertSaid(description);
            assertTrue(LANGUAGE.get(description).getAsString().length() <= LONGEST_DESCRIPTION, description);
            if (setting.defaultValue() instanceof Enum<?>) {
                setting.examples().forEach(value -> assertSaid(SettingWords.choice(setting, value)));
            }
            if (setting.defaultValue() instanceof List<?>) {
                assertSaid("temper.settings.setting." + setting.key() + ".placeholder");
            }
        }
    }

    @Test
    void everyPageAndGroupHasAName() {
        for (SettingPages page : SettingPages.values()) {
            assertSaid("temper.settings.page." + page.name().toLowerCase(Locale.ROOT));
            page.groups().forEach(group -> assertSaid("temper.settings.caption." + group.name()));
        }
    }

    @Test
    void everyChoiceOfThePlayersOwnHasAName() {
        for (Enum<?>[] choices : List.of(SwapChooser.values(), DisabledDescriptions.values())) {
            String key = choices[0] instanceof SwapChooser ? "swap_chooser" : "disabled_descriptions";
            assertSaid("temper.settings.setting." + key);
            assertSaid("temper.settings.setting." + key + ".description");
            for (Enum<?> choice : choices) {
                assertSaid("temper.settings.value." + key + "." + choice.name().toLowerCase(Locale.ROOT));
            }
        }
    }
}
