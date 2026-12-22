package com.thenathe.temper.repair;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * A repair rule from the settings file, which replaces the built-in ones for the items it names.
 *
 * @param item an item id, or a tag with {@code #} in front
 * @param material likewise
 * @param units how many of the material make a full repair
 */
public record RepairOverride(String item, String material, int units) {
    private static final int MOST_UNITS = 64;

    public static List<RepairOverride> readList(JsonElement json) {
        if (!(json instanceof JsonArray array)) {
            throw new JsonParseException("expected a list such as [{\"item\": \"minecraft:mace\", \"material\": \"minecraft:breeze_rod\", \"units\": 2}]");
        }
        List<RepairOverride> overrides = new ArrayList<>();
        for (JsonElement entry : array) {
            overrides.add(read(entry));
        }
        return List.copyOf(overrides);
    }

    private static RepairOverride read(JsonElement json) {
        if (!(json instanceof JsonObject object)) {
            throw new JsonParseException(json + " isn't a repair rule");
        }
        int units = object.get("units") instanceof JsonPrimitive primitive && primitive.isNumber() ? primitive.getAsInt() : 1;
        if (units < 1 || units > MOST_UNITS) {
            throw new JsonParseException("units must be from 1 to " + MOST_UNITS);
        }
        return new RepairOverride(readName(object, "item"), readName(object, "material"), units);
    }

    private static String readName(JsonObject object, String field) {
        String name = object.get(field) instanceof JsonPrimitive primitive && primitive.isString() ? primitive.getAsString() : "";
        if (name.isEmpty() || Identifier.tryParse(withoutHash(name)) == null) {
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

    private static String withoutHash(String name) {
        return name.startsWith("#") ? name.substring(1) : name;
    }

    /** The items a name in a rule stands for; empty if nothing by that name exists. */
    static HolderSet<Item> resolve(String name, HolderGetter<Item> items) {
        Identifier id = Identifier.parse(withoutHash(name));
        if (name.startsWith("#")) {
            return items.get(TagKey.create(Registries.ITEM, id)).<HolderSet<Item>>map(tag -> tag).orElse(HolderSet.empty());
        }
        return items.get(ResourceKey.create(Registries.ITEM, id)).<HolderSet<Item>>map(HolderSet::direct).orElse(HolderSet.empty());
    }
}
