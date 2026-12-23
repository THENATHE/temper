package com.thenathe.temper;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class TestResources {
    private TestResources() {
    }

    public static JsonObject read(String path) {
        try (InputStream file = TestResources.class.getResourceAsStream(path)) {
            assertNotNull(file, path + " is missing");
            return JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException problem) {
            throw new AssertionError(problem);
        }
    }

    /** Temper's texts, and the game's own where Temper uses them. */
    public static JsonObject language() {
        JsonObject language = read("/assets/minecraft/lang/en_us.json");
        read("/assets/temper/lang/en_us.json").entrySet().forEach(entry -> language.add(entry.getKey(), entry.getValue()));
        return language;
    }
}
