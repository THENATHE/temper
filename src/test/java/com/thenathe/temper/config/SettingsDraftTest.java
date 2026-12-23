package com.thenathe.temper.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import com.thenathe.temper.durability.MendingMode;
import org.junit.jupiter.api.Test;

class SettingsDraftTest {
    @Test
    void onlyWhatDiffersIsHandedOver() {
        SettingsDraft draft = new SettingsDraft(SettingValues.DEFAULTS.with(Settings.SALVAGE_PERCENT, 30));
        assertTrue(draft.changes().isEmpty());
        draft.set(Settings.SALVAGE_PERCENT, 40);
        draft.set(Settings.SALVAGE, false);
        draft.set(Settings.SALVAGE, true);
        assertEquals("{\"salvage_percent\":40}", draft.handOver().toString());
        assertTrue(draft.handOver().isEmpty());
        assertEquals(40, draft.get(Settings.SALVAGE_PERCENT));
    }

    @Test
    void refusesWhatDoesntGoTogether() {
        SettingsDraft draft = new SettingsDraft(SettingValues.DEFAULTS);
        assertThrows(JsonParseException.class, () -> draft.set(Settings.BROKEN_FOR_ALL, true));
        assertFalse(draft.get(Settings.BROKEN_FOR_ALL));
        draft.set(Settings.MENDING, MendingMode.VANILLA);
        draft.set(Settings.BROKEN_FOR_ALL, true);
        assertEquals(2, draft.changes().size());
    }

    @Test
    void numbersKnowTheirRange() {
        for (Setting<?> setting : Settings.ALL) {
            if (setting.defaultValue() instanceof Number number) {
                assertTrue(setting.range().least() <= number.doubleValue() && number.doubleValue() <= setting.range().most(), setting.key());
            }
        }
    }
}
