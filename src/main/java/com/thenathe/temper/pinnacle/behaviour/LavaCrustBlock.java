package com.thenathe.temper.pinnacle.behaviour;

import com.thenathe.temper.Temper;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lava that carries Frost Walker's wearer for a moment. The block remembers which lava it was and still counts as that
 * lava, so whatever removes it, time included, leaves the lava behind. Nothing about it is kept outside the world.
 */
public final class LavaCrustBlock extends Block {
    /** As in the lava block: 0 for a source, otherwise how far it has flowed. */
    private static final IntegerProperty LEVEL = BlockStateProperties.LEVEL;
    /** About to melt. */
    public static final BooleanProperty HOT = BooleanProperty.create("hot");

    private static final int HOT_TICKS = 20;
    /** Lower than a whole block, and with an open underside, because lava doesn't flow past sides that are closed. */
    private static final VoxelShape COLLISION = Block.box(0, 1, 0, 16, 15, 16);
    private static final VoxelShape OUTLINE = Block.box(0, 0, 0, 16, 15, 16);

    private static final ResourceKey<Block> KEY = ResourceKey.create(Registries.BLOCK, Temper.id("lava_crust"));
    public static final LavaCrustBlock BLOCK = Registry.register(BuiltInRegistries.BLOCK, KEY, new LavaCrustBlock(
            BlockBehaviour.Properties.of()
                    .setId(KEY)
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(0.5F)
                    .lightLevel(state -> 15)
                    .noOcclusion()
                    .noLootTable()
                    .pushReaction(PushReaction.IMMOVEABLE)
                    .isValidSpawn((state, level, pos, type) -> false)
                    .isRedstoneConductor((state, level, pos) -> false)));

    private LavaCrustBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0).setValue(HOT, false));
    }

    static void register() {
        // Loading the class registers the block.
    }

    /** The crust on this lava. */
    static BlockState on(BlockState lava) {
        return BLOCK.defaultBlockState().setValue(LEVEL, lava.getValue(LiquidBlock.LEVEL));
    }

    private static int solidTicks() {
        return TemperConfig.get(Settings.FROST_WALKER_CRUST_SECONDS) * SharedConstants.TICKS_PER_SECOND;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL, HOT);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, state.getValue(LEVEL)).getFluidState();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, solidTicks());
        }
    }

    /** Holds while a wearer is within reach, so nobody who stands still sinks. Then it glows for a second, and melts. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (FrostWalkerPinnacle.isNeededAt(level, pos)) {
            level.setBlockAndUpdate(pos, state.setValue(HOT, false));
            level.scheduleTick(pos, this, solidTicks());
        } else if (!state.getValue(HOT)) {
            level.setBlockAndUpdate(pos, state.setValue(HOT, true));
            level.scheduleTick(pos, this, HOT_TICKS);
        } else {
            level.setBlockAndUpdate(pos, state.getFluidState().createLegacyBlock());
        }
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return ItemStack.EMPTY;
    }
}
