package com.thenathe.temper.pinnacle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** How often an item has had a pinnacle upgrade. The count never goes down, and each one makes the next dearer. */
public record PinnacleHistory(int upgrades) {
    public static final PinnacleHistory NONE = new PinnacleHistory(0);

    public static final Codec<PinnacleHistory> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.INT.optionalFieldOf("upgrades", 0).forGetter(PinnacleHistory::upgrades)
    ).apply(fields, PinnacleHistory::new));

    public static final StreamCodec<ByteBuf, PinnacleHistory> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(PinnacleHistory::new, PinnacleHistory::upgrades);

    public PinnacleHistory next() {
        return new PinnacleHistory(upgrades + 1);
    }
}
