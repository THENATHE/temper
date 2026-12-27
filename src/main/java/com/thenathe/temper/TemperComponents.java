package com.thenathe.temper;

import com.mojang.serialization.Codec;
import com.thenathe.temper.history.ItemHistory;
import com.thenathe.temper.leveling.EarnedMaximums;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.pinnacle.PinnacleHistory;
import com.thenathe.temper.swapping.RestingEnchantments;
import java.util.function.UnaryOperator;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.Unit;

/** What Temper stores on items. */
public final class TemperComponents {
    // Progress changes on almost every use; without ignoreSwapAnimation the held item would bob each time.
    public static final DataComponentType<UseProgress> PROGRESS = register("progress", builder -> builder
            .persistent(UseProgress.CODEC).networkSynchronized(UseProgress.STREAM_CODEC).cacheEncoding().ignoreSwapAnimation());

    /**
     * Levels of enchantments that others on the item exclude, or that the player switched off. Their progress is in
     * {@link #PROGRESS} like any other's.
     */
    public static final DataComponentType<RestingEnchantments> RESTING_ENCHANTMENTS = register("resting_enchantments", builder -> builder
            .persistent(RestingEnchantments.CODEC).networkSynchronized(RestingEnchantments.STREAM_CODEC).cacheEncoding());

    /** On animal armour and harnesses: proof that a maximum was earned there, without which only its first level can move elsewhere. */
    public static final DataComponentType<EarnedMaximums> EARNED_MAXIMUMS = register("earned_maximums", builder -> builder
            .persistent(EarnedMaximums.CODEC).networkSynchronized(EarnedMaximums.STREAM_CODEC).ignoreSwapAnimation());

    public static final DataComponentType<PinnacleHistory> PINNACLE_HISTORY = register("pinnacle_history", builder -> builder
            .persistent(PinnacleHistory.CODEC).networkSynchronized(PinnacleHistory.STREAM_CODEC));

    /** On a librarian's book whose enchantment is only chosen once it has been paid for. */
    public static final DataComponentType<Unit> UNIDENTIFIED = register("unidentified", builder -> builder
            .persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** On a block picked up with Silk Touch II: proof that its block data comes from this world, so placing it may put that back. */
    public static final DataComponentType<String> BLOCK_DATA_SEAL = register("block_data_seal", builder -> builder
            .persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /**
     * On the item shown in a smithing table's result slot before the upgrade is paid for. Saveable only because clients hash every
     * component of an item they click, which needs a codec.
     */
    public static final DataComponentType<Unit> PINNACLE_PREVIEW = register("pinnacle_preview", builder -> builder
            .persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /**
     * Up to 0.4.1, on an item whose curse was taken for a lower price at the table. It means nothing any more and isn't put on
     * anything, but items that have it couldn't be read without it. It goes when the curse does.
     */
    public static final DataComponentType<Unit> BARGAINED_CURSE = register("bargained_curse", builder -> builder
            .persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    // Written while the item is in use, like the progress.
    public static final DataComponentType<ItemHistory> HISTORY = register("history", builder -> builder
            .persistent(ItemHistory.CODEC).networkSynchronized(ItemHistory.STREAM_CODEC).ignoreSwapAnimation());

    private TemperComponents() {
    }

    static void register() {
        // Loading the class registers everything above.
    }

    private static <T> DataComponentType<T> register(String name, UnaryOperator<DataComponentType.Builder<T>> settings) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Temper.id(name), settings.apply(DataComponentType.builder()).build());
    }
}
