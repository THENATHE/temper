package com.thenathe.temper.config;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

/** Names in the settings file: an id, or a tag with {@code #} in front. */
public final class NamedContent {
    private NamedContent() {
    }

    static boolean isTag(String name) {
        return name.startsWith("#");
    }

    private static String withoutHash(String name) {
        return isTag(name) ? name.substring(1) : name;
    }

    /** Whether it is written properly. Whether anything goes by that name is only known once a world has loaded. */
    public static boolean isName(String name) {
        return !withoutHash(name).isEmpty() && Identifier.tryParse(withoutHash(name)) != null;
    }

    /** What the name stands for; empty if nothing by that name exists. */
    public static <T> HolderSet<T> resolve(String name, ResourceKey<? extends Registry<T>> registry, HolderGetter<T> content) {
        Identifier id = Identifier.parse(withoutHash(name));
        if (isTag(name)) {
            return content.get(TagKey.create(registry, id)).<HolderSet<T>>map(tag -> tag).orElse(HolderSet.empty());
        }
        return content.get(ResourceKey.create(registry, id)).<HolderSet<T>>map(HolderSet::direct).orElse(HolderSet.empty());
    }
}
