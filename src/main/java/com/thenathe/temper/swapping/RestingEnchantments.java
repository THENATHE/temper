package com.thenathe.temper.swapping;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thenathe.temper.TemperComponents;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * The enchantments an item holds at rest because others on it exclude them, with their levels. Kept by id and with
 * every field optional, for the same reasons as {@link com.thenathe.temper.leveling.UseProgress}, which also holds
 * the progress of these.
 */
public record RestingEnchantments(Map<ResourceKey<Enchantment>, Integer> levels) {
    public static final RestingEnchantments NONE = new RestingEnchantments(Map.of());

    public static final Codec<RestingEnchantments> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.unboundedMap(ResourceKey.codec(Registries.ENCHANTMENT), Codec.INT)
                    .optionalFieldOf("levels", Map.of()).forGetter(RestingEnchantments::levels)
    ).apply(fields, RestingEnchantments::new));

    public static final StreamCodec<ByteBuf, RestingEnchantments> STREAM_CODEC = ByteBufCodecs
            .<ByteBuf, ResourceKey<Enchantment>, Integer, Map<ResourceKey<Enchantment>, Integer>>map(
                    HashMap::new, ResourceKey.streamCodec(Registries.ENCHANTMENT), ByteBufCodecs.VAR_INT)
            .map(RestingEnchantments::new, RestingEnchantments::levels);

    public RestingEnchantments {
        levels = Map.copyOf(levels);
    }

    public int of(ResourceKey<Enchantment> enchantment) {
        return levels.getOrDefault(enchantment, 0);
    }

    public boolean has(ResourceKey<Enchantment> enchantment) {
        return levels.containsKey(enchantment);
    }

    public static RestingEnchantments on(ItemStack stack) {
        return stack.getOrDefault(TemperComponents.RESTING_ENCHANTMENTS, NONE);
    }

    public static void put(ItemStack stack, Map<ResourceKey<Enchantment>, Integer> levels) {
        if (levels.isEmpty()) {
            stack.remove(TemperComponents.RESTING_ENCHANTMENTS);
        } else {
            stack.set(TemperComponents.RESTING_ENCHANTMENTS, new RestingEnchantments(levels));
        }
    }
}
