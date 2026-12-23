package com.thenathe.temper.repair;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * An iron ingot used on a chipped or damaged anvil while sneaking takes it back one stage. As with any block that opens,
 * using it without sneaking opens it, whatever is held.
 */
public final class AnvilBlockRepair {
    private AnvilBlockRepair() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(AnvilBlockRepair::use);
    }

    private static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        ItemStack iron = player.getItemInHand(hand);
        if (!TemperConfig.get(Settings.ANVIL_BLOCK_REPAIR) || !iron.is(Items.IRON_INGOT) || !player.isSecondaryUseActive() || player.isSpectator()
                || !player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }
        BlockState repaired = repaired(level.getBlockState(pos));
        if (repaired == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, repaired, Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, repaired));
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 1.2F);
            player.awardStat(Stats.ITEM_USED.get(iron.getItem()));
            iron.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    private static @Nullable BlockState repaired(BlockState state) {
        if (state.is(Blocks.DAMAGED_ANVIL)) {
            return Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, state.getValue(AnvilBlock.FACING));
        }
        return state.is(Blocks.CHIPPED_ANVIL) ? Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, state.getValue(AnvilBlock.FACING)) : null;
    }
}
