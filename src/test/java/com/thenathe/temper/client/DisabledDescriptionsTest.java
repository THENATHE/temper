package com.thenathe.temper.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

class DisabledDescriptionsTest {
    @Test
    void onlyInactiveOnesCanGoWithout() {
        for (DisabledDescriptions choice : DisabledDescriptions.values()) {
            assertTrue(choice.explains(true, true));
            assertFalse(choice.explains(false, true));
            assertFalse(choice.explains(false, false));
        }
        assertTrue(DisabledDescriptions.ALL.explains(true, false));
        assertFalse(DisabledDescriptions.HIDE.explains(true, false));
    }

    @Test
    void theFileUsesItsOwnNamesAndUnknownOnesMeanTheDefault() {
        ClientSettings settings = new Gson().fromJson("{\"disabled_descriptions\": \"hide\", \"swap_chooser\": \"menu\"}", ClientSettings.class);
        assertEquals(DisabledDescriptions.HIDE, settings.disabledDescriptions());
        assertEquals(SwapChooser.MENU, settings.swapChooser());
        for (String file : new String[] {"{}", "{\"disabled_descriptions\": \"some\", \"swap_chooser\": \"list\"}"}) {
            settings = new Gson().fromJson(file, ClientSettings.class);
            assertEquals(DisabledDescriptions.ALL, settings.disabledDescriptions());
            assertEquals(SwapChooser.WHEEL, settings.swapChooser());
        }
    }

    @Test
    void whoChoseTheStripGetsTheMenu() {
        Gson gson = new Gson();
        ClientSettings settings = gson.fromJson("{\"swap_chooser\": \"strip\", \"sounds\": false}", ClientSettings.class);
        assertEquals(SwapChooser.MENU, settings.swapChooser());
        assertFalse(settings.sounds);
        assertTrue(gson.toJson(settings).contains("\"swap_chooser\":\"menu\""));
    }
}
