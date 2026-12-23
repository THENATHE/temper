package com.thenathe.temper.repair;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.thenathe.temper.config.NamedContent;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/**
 * A repair rule from the settings file, which replaces the built-in ones for the items it names.
 *
 * @param item an item id, or a tag with {@code #} in front
 * @param material likewise
 * @param units how many of the material make a full repair
 */
public record RepairOverride(String item, String material, int units) {
    private static final int MOST_UNITS = 64;
    private static final Pattern LINE = Pattern.compile("(?<item>\\S+)\\s*=\\s*(?:(?<units>\\d{1,3})\\s*x\\s+)?(?<material>\\S+)");

    /** An entry with a mistake in it is left out, with the reason in {@code problems}. */
    public static List<RepairOverride> readList(JsonElement json, List<String> problems) {
        if (!(json instanceof JsonArray array)) {
            throw new JsonParseException("expected a list such as [{\"item\": \"minecraft:mace\", \"material\": \"minecraft:breeze_rod\", \"units\": 2}]");
        }
        List<RepairOverride> overrides = new ArrayList<>();
        for (JsonElement entry : array) {
            try {
                overrides.add(read(entry));
            } catch (JsonParseException problem) {
                problems.add(entry + ": " + problem.getMessage());
            }
        }
        return List.copyOf(overrides);
    }

    private static RepairOverride read(JsonElement json) {
        if (!(json instanceof JsonObject object)) {
            throw new JsonParseException("isn't a repair rule");
        }
        return new RepairOverride(readName(object, "item"), readName(object, "material"), readUnits(object));
    }

    private static int readUnits(JsonObject object) {
        if (!object.has("units")) {
            return 1;
        }
        if (object.get("units") instanceof JsonPrimitive primitive && primitive.isNumber()) {
            double units = primitive.getAsDouble();
            if (units == Math.rint(units) && units >= 1 && units <= MOST_UNITS) {
                return (int) units;
            }
        }
        throw new JsonParseException("units must be a whole number from 1 to " + MOST_UNITS);
    }

    private static String readName(JsonObject object, String field) {
        String name = object.get(field) instanceof JsonPrimitive primitive && primitive.isString() ? primitive.getAsString() : "";
        if (!NamedContent.isName(name)) {
            throw new JsonParseException("a repair rule needs an item or tag as its \"" + field + "\"");
        }
        return name;
    }

    public static JsonElement writeList(List<RepairOverride> overrides) {
        JsonArray array = new JsonArray();
        for (RepairOverride override : overrides) {
            JsonObject object = new JsonObject();
            object.addProperty("item", override.item);
            object.addProperty("material", override.material);
            object.addProperty("units", override.units);
            array.add(object);
        }
        return array;
    }

    /** The rule on one line, such as {@code minecraft:mace = 2 x minecraft:breeze_rod}. */
    public String toText() {
        return item + " = " + units + " x " + material;
    }

    /** Reads {@link #toText} back; the number can be left out. Null if it isn't a rule. */
    public static @Nullable RepairOverride fromText(String text) {
        Matcher matcher = LINE.matcher(text.trim());
        if (!matcher.matches() || !NamedContent.isName(matcher.group("item")) || !NamedContent.isName(matcher.group("material"))) {
            return null;
        }
        int units = matcher.group("units") == null ? 1 : Integer.parseInt(matcher.group("units"));
        return units >= 1 && units <= MOST_UNITS ? new RepairOverride(matcher.group("item"), matcher.group("material"), units) : null;
    }

    static HolderSet<Item> resolve(String name) {
        return NamedContent.resolve(name, Registries.ITEM, BuiltInRegistries.ITEM);
    }
}
