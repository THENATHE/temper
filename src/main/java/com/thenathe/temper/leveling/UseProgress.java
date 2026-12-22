package com.thenathe.temper.leveling;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * How far each enchantment on an item is towards its next level. Enchantments are held by id rather than by registry
 * entry, so an item survives losing the mod one of its enchantments came from. Every field of the saved form is
 * optional: later versions can add more without making older items unreadable.
 */
public record UseProgress(Map<ResourceKey<Enchantment>, Integer> points) {
    public static final UseProgress NONE = new UseProgress(Map.of());

    public static final Codec<UseProgress> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.unboundedMap(ResourceKey.codec(Registries.ENCHANTMENT), Codec.INT)
                    .optionalFieldOf("points", Map.of()).forGetter(UseProgress::points)
    ).apply(fields, UseProgress::new));

    public static final StreamCodec<ByteBuf, UseProgress> STREAM_CODEC = ByteBufCodecs
            .<ByteBuf, ResourceKey<Enchantment>, Integer, Map<ResourceKey<Enchantment>, Integer>>map(
                    HashMap::new, ResourceKey.streamCodec(Registries.ENCHANTMENT), ByteBufCodecs.VAR_INT)
            .map(UseProgress::new, UseProgress::points);

    public UseProgress {
        points = Map.copyOf(points);
    }

    public int of(ResourceKey<Enchantment> enchantment) {
        return points.getOrDefault(enchantment, 0);
    }

    public boolean isEmpty() {
        return points.isEmpty();
    }

    public UseProgress keeping(Predicate<ResourceKey<Enchantment>> kept) {
        Map<ResourceKey<Enchantment>, Integer> remaining = new HashMap<>(points);
        remaining.keySet().removeIf(kept.negate());
        return remaining.size() == points.size() ? this : new UseProgress(remaining);
    }
}
