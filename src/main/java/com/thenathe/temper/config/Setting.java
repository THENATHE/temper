package com.thenathe.temper.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.repair.RepairOverride;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * One entry of {@code config/temper.json}. The key is the name in the file and in the command. One that has to change
 * goes into {@link FormerKeys}, so that nobody's settings are lost.
 *
 * @param whenWorldLoads the game only reads this while a world loads, so a change waits for the next load
 * @param reader turns the JSON value into a setting, or throws {@link JsonParseException} with a reason
 * @param examples what the command suggests
 * @param range for numbers, what they may be
 */
public record Setting<T>(String key, T defaultValue, boolean whenWorldLoads, Reader<T> reader,
        Function<T, JsonElement> writer, List<String> examples, @Nullable Range range) {

    /** Both ends are allowed. */
    public record Range(double least, double most) {
    }

    /** Turns JSON into a value. What can be left out without losing the rest goes into {@code problems}. */
    interface Reader<T> {
        T read(JsonElement json, List<String> problems);
    }

    public static Setting<Boolean> flag(String key, boolean defaultValue) {
        return new Setting<>(key, defaultValue, false, (json, problems) -> readBoolean(json), JsonPrimitive::new, List.of("true", "false"), null);
    }

    static Setting<Integer> number(String key, int defaultValue, int least, int most) {
        return new Setting<>(key, defaultValue, false, (json, problems) -> readNumber(json, least, most), JsonPrimitive::new,
                List.of(String.valueOf(defaultValue)), new Range(least, most));
    }

    static Setting<Double> decimal(String key, double defaultValue, double least, double most) {
        return new Setting<>(key, defaultValue, false, (json, problems) -> readDecimal(json, least, most), JsonPrimitive::new,
                List.of(String.valueOf(defaultValue)), new Range(least, most));
    }

    static Setting<MendingMode> mending(String key, MendingMode defaultValue) {
        List<String> names = Arrays.stream(MendingMode.values()).map(MendingMode::key).toList();
        return new Setting<>(key, defaultValue, false, (json, problems) -> readMending(json), mode -> new JsonPrimitive(mode.key()), names, null);
    }

    /** One of a few named choices, written in lower case. */
    static <E extends Enum<E>> Setting<E> choice(String key, Class<E> choices, E defaultValue) {
        List<String> names = Arrays.stream(choices.getEnumConstants()).map(Setting::nameOf).toList();
        return new Setting<>(key, defaultValue, false, (json, problems) -> readChoice(json, choices, names),
                choice -> new JsonPrimitive(nameOf(choice)), names, null);
    }

    private static String nameOf(Enum<?> choice) {
        return choice.name().toLowerCase(Locale.ROOT);
    }

    static Setting<List<Identifier>> identifiers(String key, List<Identifier> defaultValue) {
        return new Setting<>(key, defaultValue, false, (json, problems) -> readIdentifiers(json), Setting::writeIdentifiers, List.of("[]"), null);
    }

    /** Ids, or tags with {@code #} in front. */
    static Setting<List<String>> names(String key, List<String> defaultValue) {
        return new Setting<>(key, defaultValue, false, Setting::readNames, Setting::writeNames, List.of("[]"), null);
    }

    static Setting<List<RepairOverride>> repairs(String key) {
        return new Setting<>(key, List.of(), false, RepairOverride::readList, RepairOverride::writeList, List.of("[]"), null);
    }

    /** The same setting, marked as one that waits for the next world load. */
    Setting<T> onWorldLoad() {
        return new Setting<>(key, defaultValue, true, reader, writer, examples, range);
    }

    /** What an operator typed: any JSON value, or a bare word. */
    public T parse(String text) {
        JsonElement json;
        try {
            json = JsonParser.parseString(text);
        } catch (JsonParseException notJson) {
            json = new JsonPrimitive(text);
        }
        List<String> problems = new ArrayList<>();
        T value = reader.read(json, problems);
        if (!problems.isEmpty()) {
            throw new JsonParseException(String.join("; ", problems));
        }
        return value;
    }

    public String describe(T value) {
        JsonElement json = writer.apply(value);
        return json.isJsonPrimitive() ? json.getAsString() : json.toString();
    }

    private static boolean readBoolean(JsonElement json) {
        if (json instanceof JsonPrimitive primitive && primitive.isBoolean()) {
            return primitive.getAsBoolean();
        }
        throw new JsonParseException("expected true or false");
    }

    private static int readNumber(JsonElement json, int least, int most) {
        if (json instanceof JsonPrimitive primitive && primitive.isNumber()) {
            double value = primitive.getAsDouble();
            if (value == Math.rint(value) && value >= least && value <= most) {
                return (int) value;
            }
        }
        throw new JsonParseException("expected a whole number from " + least + " to " + most);
    }

    private static double readDecimal(JsonElement json, double least, double most) {
        if (json instanceof JsonPrimitive primitive && primitive.isNumber()) {
            double value = primitive.getAsDouble();
            if (value >= least && value <= most) {
                return value;
            }
        }
        throw new JsonParseException("expected a number from " + least + " to " + most);
    }

    private static MendingMode readMending(JsonElement json) {
        if (json instanceof JsonPrimitive primitive && primitive.isString()) {
            String name = primitive.getAsString().toLowerCase(Locale.ROOT);
            for (MendingMode mode : MendingMode.values()) {
                if (mode.key().equals(name)) {
                    return mode;
                }
            }
        }
        throw new JsonParseException("expected one of " + Arrays.stream(MendingMode.values()).map(MendingMode::key).toList());
    }

    private static <E extends Enum<E>> E readChoice(JsonElement json, Class<E> choices, List<String> names) {
        if (json instanceof JsonPrimitive primitive && primitive.isString()) {
            int index = names.indexOf(primitive.getAsString().toLowerCase(Locale.ROOT));
            if (index >= 0) {
                return choices.getEnumConstants()[index];
            }
        }
        throw new JsonParseException("expected one of " + names);
    }

    private static List<Identifier> readIdentifiers(JsonElement json) {
        if (!(json instanceof JsonArray array)) {
            throw new JsonParseException("expected a list of ids such as [\"minecraft:mending\"]");
        }
        List<Identifier> ids = new ArrayList<>();
        for (JsonElement entry : array) {
            Identifier id = entry.isJsonPrimitive() ? Identifier.tryParse(entry.getAsString()) : null;
            if (id == null) {
                throw new JsonParseException(entry + " is not an id");
            }
            ids.add(id);
        }
        return List.copyOf(ids);
    }

    private static JsonElement writeIdentifiers(List<Identifier> ids) {
        JsonArray array = new JsonArray();
        ids.forEach(id -> array.add(id.toString()));
        return array;
    }

    private static List<String> readNames(JsonElement json, List<String> problems) {
        if (!(json instanceof JsonArray array)) {
            throw new JsonParseException("expected a list of ids or tags such as [\"minecraft:spawner\", \"#minecraft:dirt\"]");
        }
        List<String> names = new ArrayList<>();
        for (JsonElement entry : array) {
            String name = entry.isJsonPrimitive() ? entry.getAsString() : "";
            if (NamedContent.isName(name)) {
                names.add(name);
            } else {
                problems.add(entry + " is not an id or a tag");
            }
        }
        return List.copyOf(names);
    }

    private static JsonElement writeNames(List<String> names) {
        JsonArray array = new JsonArray();
        names.forEach(array::add);
        return array;
    }
}
