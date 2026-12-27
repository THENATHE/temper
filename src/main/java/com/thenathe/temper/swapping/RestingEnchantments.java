package com.thenathe.temper.swapping;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thenathe.temper.TemperComponents;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * The enchantments an item holds out of action, with their levels. Kept by id and with every field optional, for the
 * same reasons as {@link com.thenathe.temper.leveling.UseProgress}, which also holds the progress of these.
 *
 * @param switchedOff those the player switched off. The others are at rest because something on the item excludes them.
 */
public record RestingEnchantments(Map<ResourceKey<Enchantment>, Integer> levels, Set<ResourceKey<Enchantment>> switchedOff) {
    public static final RestingEnchantments NONE = new RestingEnchantments(Map.of(), Set.of());

    public static final Codec<RestingEnchantments> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.unboundedMap(ResourceKey.codec(Registries.ENCHANTMENT), Codec.INT)
                    .optionalFieldOf("levels", Map.of()).forGetter(RestingEnchantments::levels),
            ResourceKey.codec(Registries.ENCHANTMENT).listOf()
                    .optionalFieldOf("switched_off", List.of()).forGetter(resting -> List.copyOf(resting.switchedOff))
    ).apply(fields, (levels, switchedOff) -> new RestingEnchantments(levels, Set.copyOf(switchedOff))));

    public static final StreamCodec<ByteBuf, RestingEnchantments> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.<ByteBuf, ResourceKey<Enchantment>, Integer, Map<ResourceKey<Enchantment>, Integer>>map(
                    HashMap::new, ResourceKey.streamCodec(Registries.ENCHANTMENT), ByteBufCodecs.VAR_INT),
            RestingEnchantments::levels,
            ResourceKey.streamCodec(Registries.ENCHANTMENT).apply(ByteBufCodecs.list()),
            resting -> List.copyOf(resting.switchedOff),
            (levels, switchedOff) -> new RestingEnchantments(levels, Set.copyOf(switchedOff)));

    public RestingEnchantments {
        levels = Map.copyOf(levels);
        Set<ResourceKey<Enchantment>> present = new HashSet<>(switchedOff);
        present.retainAll(levels.keySet());
        switchedOff = Set.copyOf(present);
    }

    public int of(ResourceKey<Enchantment> enchantment) {
        return levels.getOrDefault(enchantment, 0);
    }

    public boolean has(ResourceKey<Enchantment> enchantment) {
        return levels.containsKey(enchantment);
    }

    public boolean isSwitchedOff(ResourceKey<Enchantment> enchantment) {
        return switchedOff.contains(enchantment);
    }

    public static RestingEnchantments on(ItemStack stack) {
        return stack.getOrDefault(TemperComponents.RESTING_ENCHANTMENTS, NONE);
    }

    /** What was switched off stays that way, if it is still among these. */
    public static void put(ItemStack stack, Map<ResourceKey<Enchantment>, Integer> levels) {
        put(stack, levels, on(stack).switchedOff());
    }

    public static void put(ItemStack stack, Map<ResourceKey<Enchantment>, Integer> levels, Set<ResourceKey<Enchantment>> switchedOff) {
        if (levels.isEmpty()) {
            stack.remove(TemperComponents.RESTING_ENCHANTMENTS);
        } else {
            stack.set(TemperComponents.RESTING_ENCHANTMENTS, new RestingEnchantments(levels, switchedOff));
        }
    }
}
