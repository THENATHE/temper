package com.thenathe.temper.table;

import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * What stands around an enchanting table, read once when a player opens it.
 *
 * @param shelved enchantments on the books in nearby chiseled bookshelves
 * @param canMove whether a grindstone in range lets enchantments be moved onto books
 */
public record TableSurroundings(int books, Set<ResourceKey<Enchantment>> shelved, boolean canMove) {
    public static final StreamCodec<ByteBuf, TableSurroundings> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TableSurroundings::books,
            ByteBufCodecs.collection(HashSet::new, ResourceKey.streamCodec(Registries.ENCHANTMENT)), surroundings -> new HashSet<>(surroundings.shelved()),
            ByteBufCodecs.BOOL, TableSurroundings::canMove,
            TableSurroundings::new);

    public TableSurroundings {
        shelved = Set.copyOf(shelved);
    }
}
