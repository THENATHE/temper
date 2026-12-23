package com.thenathe.temper.client;

import com.google.gson.JsonObject;
import com.thenathe.temper.config.SettingValues;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.network.TemperNetworking.SavedSettingsPayload;
import java.util.ArrayList;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * What the server's settings file says, for the settings screen.
 *
 * @param keys the settings the server knows, which can be more or fewer than this version has
 */
record ServerSettings(SettingValues values, Set<String> keys) {
    /** Null while not connected, or on a server without Temper or with a version that doesn't send this. */
    private static @Nullable ServerSettings current;
    private static boolean mayChange;

    static @Nullable ServerSettings current() {
        return current;
    }

    static boolean mayChange() {
        return mayChange;
    }

    static void receive(SavedSettingsPayload payload) {
        JsonObject json = TemperConfig.parse(payload.json());
        current = new ServerSettings(SettingValues.read(json, new ArrayList<>()), Set.copyOf(json.keySet()));
    }

    static void receiveAccess(boolean allowed) {
        mayChange = allowed;
    }

    static void forget() {
        current = null;
        mayChange = false;
    }

    /** How many settings a newer server has that this version can't show. */
    long unknown() {
        return keys.stream().filter(key -> Settings.byKey(key) == null).count();
    }
}
