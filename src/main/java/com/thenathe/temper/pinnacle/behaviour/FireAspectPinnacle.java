package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fire Aspect III: the weapon in the main hand works like flint and steel, once the block and the weapon's own use have had
 * their turn. Fire on the ground, and with it a portal, takes sneaking: these are also the weapons people raise a shield,
 * throw and charge with.
 */
public final class FireAspectPinnacle {
    private FireAspectPinnacle() {
    }

    public static InteractionResult use(ItemStack weapon, UseOnContext context, InteractionResult result) {
        Player player = context.getPlayer();
        if (result != InteractionResult.PASS || player == null || !player.getAbilities().mayBuild
                || context.getHand() != InteractionHand.MAIN_HAND || !BehaviourPinnacles.has(weapon, Enchantments.FIRE_ASPECT)) {
            return result;
        }
        Level level = context.getLevel();
        BlockState state = level.getBlockState(context.getClickedPos());
        if (state.getBlock() instanceof TntBlock) {
            return lightTnt(weapon, player, level, context.getClickedPos());
        }
        boolean canLight = CampfireBlock.canLight(state) || CandleBlock.canLight(state) || CandleCakeBlock.canLight(state);
        if (!canLight && !player.isSecondaryUseActive()) {
            return result;
        }
        InteractionResult lit = Items.FLINT_AND_STEEL.useOn(context);
        return lit.consumesAction() ? lit : result;
    }

    private static InteractionResult lightTnt(ItemStack weapon, Player player, Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!TntBlock.prime(level, pos, player, weapon)) {
            return InteractionResult.PASS;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
        FlintAndSteelItem.playSound(level, pos, player.getSoundSource());
        weapon.hurtAndBreak(1, player, InteractionHand.MAIN_HAND.asEquipmentSlot());
        return InteractionResult.SUCCESS;
    }
}
