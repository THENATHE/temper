package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Flame II: arrows light what they land on or beside, and targets burn longer. The game's burning arrows light only the
 * very block they hit, and rain puts them out.
 */
public final class FlamePinnacle {
    /** Twice what a burning arrow does otherwise. */
    private static final float SECONDS = 10;

    private FlamePinnacle() {
    }

    private static boolean isOn(AbstractArrow arrow) {
        return arrow.getWeaponItem() != null && BehaviourPinnacles.has(arrow.getWeaponItem(), Enchantments.FLAME);
    }

    public static float burnTime(AbstractArrow arrow, float seconds) {
        return isOn(arrow) ? Math.max(seconds, SECONDS) : seconds;
    }

    /** Campfires and candles next to the block count too, being easy to miss. TNT has to be hit. */
    public static void light(AbstractArrow arrow, ServerLevel level, BlockPos hit) {
        if (!isOn(arrow)) {
            return;
        }
        if (level.getBlockState(hit).getBlock() instanceof TntBlock && arrow.mayInteract(level, hit)
                && TntBlock.prime(level, hit, arrow.getOwner() instanceof LivingEntity shooter ? shooter : null, arrow.getPickupItemStackOrigin())) {
            level.removeBlock(hit, false);
        }
        for (BlockPos pos : BlockPos.betweenClosed(hit.offset(-1, -1, -1), hit.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(pos);
            boolean canLight = CampfireBlock.canLight(state) || CandleBlock.canLight(state) || CandleCakeBlock.canLight(state);
            if (canLight && arrow.mayInteract(level, pos)) {
                level.setBlock(pos, state.setValue(BlockStateProperties.LIT, true), Block.UPDATE_ALL_IMMEDIATE);
            }
        }
    }
}
