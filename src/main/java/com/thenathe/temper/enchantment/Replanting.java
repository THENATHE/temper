package com.thenathe.temper.enchantment;

import com.thenathe.temper.TemperTags;
import com.thenathe.temper.deeds.Deed;
import com.thenathe.temper.deeds.Deeds;
import com.thenathe.temper.deeds.MiningDeeds;
import com.thenathe.temper.durability.BrokenItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;

/** A hoe that harvests every ripe crop around the one it is used on and puts one of its seeds back. */
public final class Replanting {
    private static final String AGE = "age";
    /** Commands can give any level. */
    private static final int FURTHEST_REACH = 8;
    private static final int PARTICLES_PER_CROP = 6;

    private Replanting() {
    }

    /** Harvests if the item can and the crop is ripe. False leaves the click to the game. */
    public static boolean use(UseOnContext context) {
        Player player = context.getPlayer();
        ItemStack tool = context.getItemInHand();
        int level = CustomEnchantments.level(tool, CustomEnchantments.REPLANTING);
        BlockState clicked = context.getLevel().getBlockState(context.getClickedPos());
        if (level == 0 || player == null || !player.mayBuild() || !isRipe(clicked)) {
            return false;
        }
        if (context.getLevel() instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            BlockPos center = context.getClickedPos();
            // One block's sound is enough, however many crops there are.
            serverLevel.levelEvent(null, LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, center, Block.getId(clicked));
            player.awardStat(Stats.ITEM_USED.get(tool.getItem()));
            harvestAround(serverLevel, serverPlayer, center, tool, context.getHand(), Math.min(level, FURTHEST_REACH));
        }
        return true;
    }

    /** @param reach how many blocks it goes out from the middle to each side */
    private static void harvestAround(ServerLevel level, ServerPlayer player, BlockPos center, ItemStack tool, InteractionHand hand, int reach) {
        for (BlockPos next : BlockPos.betweenClosed(center.offset(-reach, 0, -reach), center.offset(reach, 0, reach))) {
            if (tool.isEmpty() || BrokenItems.isBroken(tool)) {
                return;
            }
            BlockPos pos = next.immutable();
            if (level.isLoaded(pos) && isRipe(level.getBlockState(pos)) && level.mayInteract(player, pos)) {
                harvest(level, player, pos, tool, hand);
            }
        }
    }

    private static void harvest(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack tool, InteractionHand hand) {
        BlockState ripe = level.getBlockState(pos);
        // Mods that protect land listen here.
        if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, ripe, null)) {
            return;
        }
        boolean creative = player.hasInfiniteMaterials();
        List<ItemStack> drops = new ArrayList<>();
        if (!creative) {
            MiningDeeds.whileDropping(player, tool, () -> drops.addAll(Block.getDrops(ripe, level, pos, null, player, tool)));
        }
        ItemStack seed = ripe.getCloneItemStack(level, pos, false);
        boolean hasSeed = creative || takeOne(drops, seed) || takeOne(player.getInventory(), seed);

        level.setBlock(pos, hasSeed ? justPlanted(ripe) : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ripe), pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5,
                PARTICLES_PER_CROP, 0.25, 0.2, 0.25, 0.05);
        drops.forEach(drop -> Block.popResource(level, pos, drop));
        player.awardStat(Stats.BLOCK_MINED.get(ripe.getBlock()));
        PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(level, player, pos, ripe, null);

        Deeds.report(Deed.CROP_REPLANTED, tool, 1, player);
        tool.hurtAndBreak(1, player, hand);
    }

    private static boolean takeOne(Iterable<ItemStack> stacks, ItemStack seed) {
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty() && ItemStack.isSameItem(stack, seed)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    static boolean isRipe(BlockState state) {
        return state.is(TemperTags.REPLANTED_CROPS)
                && age(state).filter(age -> state.getValue(age).equals(age.getPossibleValues().getLast())).isPresent();
    }

    private static BlockState justPlanted(BlockState ripe) {
        return age(ripe).map(age -> ripe.setValue(age, age.getPossibleValues().getFirst())).orElse(ripe);
    }

    /** Crops have no common class; what they share is a property of this name. */
    private static Optional<IntegerProperty> age(BlockState state) {
        return state.getProperties().stream()
                .filter(property -> property.getName().equals(AGE) && property instanceof IntegerProperty)
                .map(IntegerProperty.class::cast)
                .findFirst();
    }
}
