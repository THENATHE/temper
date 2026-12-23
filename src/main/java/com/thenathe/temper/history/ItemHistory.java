package com.thenathe.temper.history;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thenathe.temper.TemperComponents;
import io.netty.buffer.ByteBuf;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * What a named item has been through: a few numbers, however long it is used. As with everything Temper stores, each
 * field of the saved form is optional.
 *
 * @param namedBy who first gave it a name in an anvil; empty if nobody did
 */
public record ItemHistory(int blocks, int kills, int repairs, int breaks, String namedBy) {
    public static final ItemHistory NONE = new ItemHistory(0, 0, 0, 0, "");

    public static final Codec<ItemHistory> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.INT.optionalFieldOf("blocks", 0).forGetter(ItemHistory::blocks),
            Codec.INT.optionalFieldOf("kills", 0).forGetter(ItemHistory::kills),
            Codec.INT.optionalFieldOf("repairs", 0).forGetter(ItemHistory::repairs),
            Codec.INT.optionalFieldOf("breaks", 0).forGetter(ItemHistory::breaks),
            Codec.STRING.optionalFieldOf("named_by", "").forGetter(ItemHistory::namedBy)
    ).apply(fields, ItemHistory::new));

    public static final StreamCodec<ByteBuf, ItemHistory> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ItemHistory::blocks,
            ByteBufCodecs.VAR_INT, ItemHistory::kills,
            ByteBufCodecs.VAR_INT, ItemHistory::repairs,
            ByteBufCodecs.VAR_INT, ItemHistory::breaks,
            ByteBufCodecs.STRING_UTF8, ItemHistory::namedBy,
            ItemHistory::new);

    public static ItemHistory of(ItemStack stack) {
        return stack.getOrDefault(TemperComponents.HISTORY, NONE);
    }

    /** Only gear with a name of its own has a history. */
    public static boolean isKeptFor(ItemStack stack) {
        return stack.has(DataComponents.CUSTOM_NAME) && stack.isDamageableItem();
    }

    static void change(ItemStack stack, UnaryOperator<ItemHistory> change) {
        stack.set(TemperComponents.HISTORY, change.apply(of(stack)));
    }

    ItemHistory withUse(int moreBlocks, int moreKills) {
        return new ItemHistory(sum(blocks, moreBlocks), sum(kills, moreKills), repairs, breaks, namedBy);
    }

    ItemHistory withRepair() {
        return new ItemHistory(blocks, kills, sum(repairs, 1), breaks, namedBy);
    }

    ItemHistory withBreak() {
        return new ItemHistory(blocks, kills, repairs, sum(breaks, 1), namedBy);
    }

    ItemHistory withName(String player) {
        return namedBy.isEmpty() ? new ItemHistory(blocks, kills, repairs, breaks, player) : this;
    }

    private static int sum(int count, int more) {
        return (int) Math.min(Integer.MAX_VALUE, (long) count + more);
    }
}
