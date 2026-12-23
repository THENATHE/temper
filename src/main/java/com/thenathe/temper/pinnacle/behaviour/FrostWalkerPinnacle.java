package com.thenathe.temper.pinnacle.behaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Frost Walker III: a crust on lava, as wide as the ice on water, that melts again behind the wearer. */
public final class FrostWalkerPinnacle {
    private static final int RADIUS = 4;
    private static final double FOOTING = 0.2;
    /** How far above the crust a wearer can be, in a jump, and still need it. */
    private static final double JUMP = 2.5;

    private FrostWalkerPinnacle() {
    }

    /** Someone stepped onto another block. As with the ice, they have to stand on something first. */
    public static void onStep(ServerLevel level, LivingEntity entity) {
        if (!entity.onGround() || !isAtWork(entity) || entity instanceof Mob && !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return;
        }
        // The crust is a little lower than a whole block, so whoever stands on it has their feet inside its space.
        BlockPos ground = BlockPos.containing(entity.getX(), entity.getY() - FOOTING, entity.getZ());
        for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-RADIUS, 0, -RADIUS), ground.offset(RADIUS, 0, RADIUS))) {
            BlockState lava = level.getBlockState(pos);
            if (lava.is(Blocks.LAVA) && isWithinReach(entity, pos) && level.getBlockState(pos.above()).isAir()) {
                BlockState crust = LavaCrustBlock.on(lava);
                if (level.isUnobstructed(crust, pos, CollisionContext.empty())) {
                    level.setBlockAndUpdate(pos, crust);
                }
            }
        }
    }

    static boolean isNeededAt(ServerLevel level, BlockPos pos) {
        AABB reach = new AABB(pos).inflate(RADIUS, 0, RADIUS).expandTowards(0, JUMP, 0);
        return !level.getEntitiesOfClass(LivingEntity.class, reach, entity -> isWithinReach(entity, pos) && isAtWork(entity)).isEmpty();
    }

    private static boolean isWithinReach(LivingEntity entity, BlockPos pos) {
        return pos.distToCenterSqr(entity.getX(), pos.getY() + 0.5, entity.getZ()) < RADIUS * RADIUS;
    }

    private static boolean isAtWork(LivingEntity entity) {
        return entity.isAlive() && !entity.isSpectator() && !entity.isPassenger()
                && !BehaviourPinnacles.equipped(entity, Enchantments.FROST_WALKER).isEmpty();
    }
}
