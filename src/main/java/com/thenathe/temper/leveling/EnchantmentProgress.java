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
public record EnchantmentProgress(Map<ResourceKey<Enchantment>, Integer> points) {
    public static final EnchantmentProgress NONE = new EnchantmentProgress(Map.of());

    public static final Codec<EnchantmentProgress> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.unboundedMap(ResourceKey.codec(Registries.ENCHANTMENT), Codec.INT)
                    .optionalFieldOf("points", Map.of()).forGetter(EnchantmentProgress::points)
    ).apply(fields, EnchantmentProgress::new));

    public static final StreamCodec<ByteBuf, EnchantmentProgress> STREAM_CODEC = ByteBufCodecs
            .<ByteBuf, ResourceKey<Enchantment>, Integer, Map<ResourceKey<Enchantment>, Integer>>map(
                    HashMap::new, ResourceKey.streamCodec(Registries.ENCHANTMENT), ByteBufCodecs.VAR_INT)
            .map(EnchantmentProgress::new, EnchantmentProgress::points);

    public EnchantmentProgress {
        points = Map.copyOf(points);
    }

    public int of(ResourceKey<Enchantment> enchantment) {
        return points.getOrDefault(enchantment, 0);
    }

    public boolean isEmpty() {
        return points.isEmpty();
    }

    public EnchantmentProgress keeping(Predicate<ResourceKey<Enchantment>> kept) {
        Map<ResourceKey<Enchantment>, Integer> remaining = new HashMap<>(points);
        remaining.keySet().removeIf(kept.negate());
        return remaining.size() == points.size() ? this : new EnchantmentProgress(remaining);
    }
}
