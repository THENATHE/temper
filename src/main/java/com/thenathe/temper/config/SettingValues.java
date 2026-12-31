package com.thenathe.temper.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A full set of setting values. Never changes; {@link #with} makes a changed copy. */
public final class SettingValues {
    public static final SettingValues DEFAULTS = new SettingValues(Map.of());

    /** Settings missing from here have their default. */
    private final Map<Setting<?>, Object> values;

    private SettingValues(Map<Setting<?>, Object> values) {
        this.values = values;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Setting<T> setting) {
        return (T) values.getOrDefault(setting, setting.defaultValue());
    }

    public <T> SettingValues with(Setting<T> setting, T value) {
        Map<Setting<?>, Object> changed = new LinkedHashMap<>(values);
        changed.put(setting, value);
        return new SettingValues(Map.copyOf(changed));
    }

    /** These values, except that the settings a world only reads while loading keep what {@code loaded} says. */
    public SettingValues keepingLoadedFrom(SettingValues loaded) {
        SettingValues result = this;
        for (Setting<?> setting : Settings.ALL) {
            if (setting.whenWorldLoads()) {
                result = result.copying(setting, loaded);
            }
        }
        return result;
    }

    /** Reads one setting from what an operator typed. */
    <T> SettingValues parsing(Setting<T> setting, String text) {
        return with(setting, setting.parse(text));
    }

    private <T> SettingValues copying(Setting<T> setting, SettingValues source) {
        return with(setting, source.get(setting));
    }

    public <T> String describe(Setting<T> setting) {
        return setting.describe(get(setting));
    }

    /**
     * Reads a settings file. Settings the file lacks, or holds a value for that makes no sense, get their default;
     * the latter are explained in {@code problems}. Keys Temper doesn't know are left to {@link #writeInto}.
     */
    public static SettingValues read(JsonObject file, List<String> problems) {
        JsonObject json = FormerKeys.renamed(file);
        SettingValues result = DEFAULTS;
        for (Setting<?> setting : Settings.ALL) {
            if (json.has(setting.key())) {
                result = result.reading(setting, json, problems);
            }
        }
        String contradiction = SettingRules.contradiction(result);
        if (contradiction != null) {
            problems.add(contradiction + "; using " + Settings.BROKEN_FOR_ALL.key() + " false");
            result = result.with(Settings.BROKEN_FOR_ALL, false);
        }
        return result;
    }

    private <T> SettingValues reading(Setting<T> setting, JsonObject json, List<String> problems) {
        List<String> leftOut = new ArrayList<>();
        try {
            SettingValues result = with(setting, setting.reader().read(json.get(setting.key()), leftOut));
            leftOut.forEach(problem -> problems.add(setting.key() + ": " + problem + "; left out"));
            return result;
        } catch (JsonParseException problem) {
            problems.add(setting.key() + ": " + problem.getMessage() + "; using " + setting.describe(setting.defaultValue()));
            return this;
        }
    }

    /** Writes every setting into {@code json}, leaving keys Temper doesn't know as they are. */
    public JsonObject writeInto(JsonObject json) {
        for (Setting<?> setting : Settings.ALL) {
            writeOne(setting, json);
        }
        return json;
    }

    /** Writes one setting into {@code json} and leaves the rest of it as it is. */
    <T> void writeOne(Setting<T> setting, JsonObject json) {
        json.add(setting.key(), setting.writer().apply(get(setting)));
    }
}
