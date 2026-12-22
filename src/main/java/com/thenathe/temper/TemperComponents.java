package com.thenathe.temper;

import com.thenathe.temper.leveling.EnchantmentProgress;
import com.thenathe.temper.pinnacle.PinnacleHistory;
import java.util.function.UnaryOperator;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Unit;

/** What Temper stores on items. */
public final class TemperComponents {
    // Progress changes on almost every use; without ignoreSwapAnimation the held item would bob each time.
    public static final DataComponentType<EnchantmentProgress> PROGRESS = register("progress", builder -> builder
            .persistent(EnchantmentProgress.CODEC).networkSynchronized(EnchantmentProgress.STREAM_CODEC).cacheEncoding().ignoreSwapAnimation());

    public static final DataComponentType<PinnacleHistory> PINNACLE_HISTORY = register("pinnacle_history", builder -> builder
            .persistent(PinnacleHistory.CODEC).networkSynchronized(PinnacleHistory.STREAM_CODEC));

    /** On a librarian's book whose enchantment is only chosen once it has been paid for. */
    public static final DataComponentType<Unit> UNIDENTIFIED = register("unidentified", builder -> builder
            .persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /**
     * On the item shown in a smithing table's result slot before the upgrade is paid for. Saveable only because clients hash every
     * component of an item they click, which needs a codec.
     */
    public static final DataComponentType<Unit> PINNACLE_PREVIEW = register("pinnacle_preview", builder -> builder
            .persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    private TemperComponents() {
    }

    static void register() {
        // Loading the class registers everything above.
    }

    private static <T> DataComponentType<T> register(String name, UnaryOperator<DataComponentType.Builder<T>> settings) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Temper.id(name), settings.apply(DataComponentType.builder()).build());
    }
}
