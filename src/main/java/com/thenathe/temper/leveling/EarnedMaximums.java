package com.thenathe.temper.leveling;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thenathe.temper.TemperComponents;
import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * The enchantments that reached their maximum through use on an item without durability. Animal armour used to get
 * everything at its maximum for nothing, and what still has such a level from then looks the same otherwise.
 */
public record EarnedMaximums(Set<ResourceKey<Enchantment>> enchantments) {
    private static final EarnedMaximums NONE = new EarnedMaximums(Set.of());

    public static final Codec<EarnedMaximums> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            ResourceKey.codec(Registries.ENCHANTMENT).listOf()
                    .optionalFieldOf("enchantments", List.of()).forGetter(earned -> List.copyOf(earned.enchantments))
    ).apply(fields, enchantments -> new EarnedMaximums(Set.copyOf(enchantments))));

    public static final StreamCodec<ByteBuf, EarnedMaximums> STREAM_CODEC = ResourceKey.streamCodec(Registries.ENCHANTMENT)
            .apply(ByteBufCodecs.list()).map(enchantments -> new EarnedMaximums(Set.copyOf(enchantments)), earned -> List.copyOf(earned.enchantments));

    /** Whether a maximum on this item could have come for nothing. */
    private static boolean needsProof(ItemStack stack) {
        return !stack.has(DataComponents.MAX_DAMAGE);
    }

    static void note(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        if (needsProof(stack)) {
            Set<ResourceKey<Enchantment>> earned = new HashSet<>(on(stack).enchantments);
            earned.add(enchantment);
            stack.set(TemperComponents.EARNED_MAXIMUMS, new EarnedMaximums(Set.copyOf(earned)));
        }
    }

    public static void forget(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        Set<ResourceKey<Enchantment>> earned = new HashSet<>(on(stack).enchantments);
        if (!earned.remove(enchantment)) {
            return;
        }
        if (earned.isEmpty()) {
            stack.remove(TemperComponents.EARNED_MAXIMUMS);
        } else {
            stack.set(TemperComponents.EARNED_MAXIMUMS, new EarnedMaximums(Set.copyOf(earned)));
        }
    }

    public static boolean isProven(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        return !needsProof(stack) || on(stack).enchantments.contains(enchantment);
    }

    private static EarnedMaximums on(ItemStack stack) {
        return stack.getOrDefault(TemperComponents.EARNED_MAXIMUMS, NONE);
    }
}
