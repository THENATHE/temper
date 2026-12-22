package com.thenathe.temper.silktouch;

import com.thenathe.temper.Temper;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.NamedContent;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jspecify.annotations.Nullable;

/** Silk Touch II: some blocks that nothing else picks up drop as themselves, with what they hold. */
public final class PickedUpBlocks {
    private static final int LEVEL_NEEDED = 2;
    private static final float EXHAUSTION = 0.005F;

    private PickedUpBlocks() {
    }

    private static boolean canPickUp(ServerLevel level, BlockState state, ItemStack tool) {
        if (!TemperConfig.get(Settings.SILK_TOUCH_PINNACLE) || state.getBlock().asItem() == Items.AIR) {
            return false;
        }
        var silkTouch = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.SILK_TOUCH);
        return silkTouch.isPresent() && EnchantmentHelper.getItemEnchantmentLevel(silkTouch.get(), tool) >= LEVEL_NEEDED && isListed(state);
    }

    private static boolean isListed(BlockState state) {
        return TemperConfig.get(Settings.SILK_TOUCH_PINNACLE_BLOCKS).stream()
                .anyMatch(name -> state.is(NamedContent.resolve(name, Registries.BLOCK, BuiltInRegistries.BLOCK)));
    }

    /**
     * Takes the place of the block's own drops and experience.
     *
     * @param blockEntity as it was after the block was removed, so what the block spilled on breaking isn't in it any more
     * @return false if the block should drop what it usually does
     */
    public static boolean pickUp(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (!canPickUp(level, state, tool)) {
            return false;
        }
        ItemStack stack = new ItemStack(state.getBlock());
        if (blockEntity != null) {
            keepContents(level, blockEntity, stack);
        }
        player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
        player.causeFoodExhaustion(EXHAUSTION);
        Block.popResource(level, pos, stack);
        return true;
    }

    /** Goes about it as the game does when a player picks a block together with its data in creative mode. */
    @SuppressWarnings("deprecation")
    private static void keepContents(ServerLevel level, BlockEntity blockEntity, ItemStack stack) {
        try (ProblemReporter.ScopedCollector problems = new ProblemReporter.ScopedCollector(blockEntity.problemPath(), Temper.LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(problems, level.registryAccess());
            blockEntity.saveCustomOnly(output);
            blockEntity.removeComponentsFromTag(output);
            // A furnace pays out its experience on breaking but still remembers it, so it would pay again every time.
            output.discard("RecipesUsed");
            BlockItem.setBlockEntityData(stack, blockEntity.getType(), output);
            stack.applyComponents(blockEntity.collectComponents());
        }
        TypedEntityData<BlockEntityType<?>> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data != null && data.type().onlyOpCanSetNbt()) {
            stack.set(TemperComponents.BLOCK_DATA_SEAL, BlockDataSeal.of(level.getServer()).seal(describe(data)));
        }
    }

    /**
     * Whether the item's block data was made here, by picking the block up. The game lets only operators place a
     * spawner that already has a creature, because players in creative mode can give an item any data they like. The
     * seal is something they can't make.
     */
    public static boolean hasGenuineData(ServerLevel level, ItemStack stack) {
        String seal = stack.get(TemperComponents.BLOCK_DATA_SEAL);
        TypedEntityData<BlockEntityType<?>> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return seal != null && data != null && BlockDataSeal.of(level.getServer()).matches(seal, describe(data));
    }

    /**
     * Gives a spawner that was placed without its data at least its creature. The seal only fits in the world that made
     * it, and a later version of the game may rewrite the data under it. This takes nothing from the item but the kind
     * of creature, and sets it as a spawn egg would, so an item that a player made up can't do more than the egg.
     *
     * @return true if the spawner has a creature now
     */
    public static boolean restoreCreature(ServerLevel level, @Nullable Player player, BlockPos pos, ItemStack stack) {
        boolean mayPlaceData = player != null && player.canUseGameMasterBlocks();
        TypedEntityData<BlockEntityType<?>> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (mayPlaceData || data == null || data.type() != BlockEntityTypes.MOB_SPAWNER || hasGenuineData(level, stack)
                || !(level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner)) {
            return false;
        }
        Optional<EntityType<?>> creature = data.copyTagWithoutId().getCompound(BaseSpawner.SPAWN_DATA_TAG)
                .flatMap(spawnData -> spawnData.getCompound(SpawnData.ENTITY_TAG))
                .flatMap(entity -> entity.read("id", EntityType.CODEC))
                .filter(type -> type.isEnabled(level.enabledFeatures()) && hasOrdinarySpawnEgg(type));
        creature.ifPresent(type -> spawner.setEntityId(type, level.getRandom()));
        return creature.isPresent();
    }

    /** The game has eggs for the wither and the ender dragon too, but keeps them out of the creative inventory. */
    private static boolean hasOrdinarySpawnEgg(EntityType<?> type) {
        if (type == EntityTypes.WITHER || type == EntityTypes.ENDER_DRAGON) {
            return false;
        }
        // SpawnEggItem.byId would take the minecart with a command block for an egg.
        return BuiltInRegistries.ITEM.componentLookup().findMatching(DataComponents.ENTITY_DATA, data -> data.type() == type)
                .anyMatch(item -> item.value() instanceof SpawnEggItem);
    }

    /** The same text for the same data every time: the game writes the entries of a compound tag in order of their names. */
    private static String describe(TypedEntityData<BlockEntityType<?>> data) {
        return BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(data.type()) + " " + data.copyTagWithoutId();
    }

    /** Names in the list that no block goes by. */
    public static List<String> unknownNames() {
        return TemperConfig.get(Settings.SILK_TOUCH_PINNACLE_BLOCKS).stream()
                .filter(name -> NamedContent.resolve(name, Registries.BLOCK, BuiltInRegistries.BLOCK).size() == 0).toList();
    }
}
