package com.thenathe.temper.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.List;

/** Settings while somebody edits them. Nothing outside changes until what differs has been handed over. */
public final class SettingsDraft {
    private SettingValues original;
    private SettingValues edited;

    public SettingsDraft(SettingValues original) {
        this.original = original;
        this.edited = original;
    }

    public <T> T get(Setting<T> setting) {
        return edited.get(setting);
    }

    public SettingValues values() {
        return edited;
    }

    /** @throws JsonParseException with the reason, and nothing changed, if the value doesn't go with the other settings */
    public <T> void set(Setting<T> setting, T value) {
        SettingValues changed = edited.with(setting, value);
        String contradiction = SettingRules.contradiction(changed);
        if (contradiction != null) {
            throw new JsonParseException(contradiction);
        }
        edited = changed;
    }

    public List<Setting<?>> changed() {
        return Settings.ALL.stream().filter(setting -> !edited.get(setting).equals(original.get(setting))).toList();
    }

    /** Only the settings that differ, so nobody else's change made in the meantime is taken back. */
    public JsonObject changes() {
        JsonObject changes = new JsonObject();
        changed().forEach(setting -> edited.writeOne(setting, changes));
        return changes;
    }

    /** Returns {@link #changes} and counts them as done. */
    public JsonObject handOver() {
        JsonObject changes = changes();
        original = edited;
        return changes;
    }
}
