package com.thenathe.temper.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Map;

/** Settings that had another name before 0.5.4, so that files, commands and other versions that use it are still understood. */
public final class FormerKeys {
    private static final Map<String, String> RENAMED = Map.of(
            "table_rework", Settings.PICK_AT_TABLE.key(),
            "bookshelf_placement", Settings.DISTANT_SHELVES_COUNT.key(),
            "durability_rework", Settings.UNBREAKING_UP_TO_FIVE.key(),
            "loot_rework", Settings.ENCHANTMENTS_HAVE_PLACES.key(),
            "no_anvil_books", Settings.ANVILS_REFUSE_BOOKS.key(),
            "guaranteed_drops", Settings.SPECIAL_GEAR_ALWAYS_DROPS.key(),
            "randomized_librarians", Settings.UNIDENTIFIED_BOOKS.key());

    private FormerKeys() {
    }

    /** The name a setting has today. A name that never changed, or that Temper doesn't know, comes back as it is. */
    public static String current(String key) {
        return RENAMED.getOrDefault(key, key);
    }

    static boolean anyIn(JsonObject json) {
        return RENAMED.keySet().stream().anyMatch(json::has);
    }

    /** The same settings under today's names, in the same order. Where both names are there, today's is the one that counts. */
    static JsonObject renamed(JsonObject json) {
        JsonObject result = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String key = current(entry.getKey());
            if (key.equals(entry.getKey()) || !json.has(key)) {
                result.add(key, entry.getValue());
            }
        }
        return result;
    }
}
