package com.thenathe.temper.deeds;

import com.thenathe.temper.history.HistoryKeeper;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** What tools do to blocks. */
public final class MiningDeeds {
    private static final float BARE_HAND_SPEED = 1.0F;

    /** Whether loot has looked at the tool's Fortune since a block began to drop. Blocks only drop on the server's thread. */
    private static boolean fortuneAsked;

    private MiningDeeds() {
    }

    static void register() {
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                onMined(serverPlayer, level, pos, state);
            }
        });
    }

    private static void onMined(ServerPlayer player, Level level, BlockPos pos, BlockState state) {
        ItemStack tool = player.getMainHandItem();
        if (state.getDestroySpeed(level, pos) <= 0 || player.hasInfiniteMaterials()) {
            return;
        }
        HistoryKeeper.countBlock(player, tool);
        if (tool.getDestroySpeed(state) > BARE_HAND_SPEED) {
            Deeds.report(Deed.BLOCK_MINED, tool, 1, player);
        }
        if (player.isEyeInFluid(FluidTags.WATER)) {
            Deeds.report(Deed.BLOCK_MINED_UNDER_WATER, player.getItemBySlot(EquipmentSlot.HEAD), 1, player);
        }
    }

    /** Loot looks at a copy of the tool, and a block can look several times, so it is only noted here. */
    public static void noteFortune(Holder<Enchantment> enchantment, int level) {
        fortuneAsked |= level > 0 && enchantment.is(Enchantments.FORTUNE);
    }

    /** Runs what a block drops when a player mines it. */
    public static void whileDropping(ServerPlayer player, Runnable drop) {
        fortuneAsked = false;
        drop.run();
        if (fortuneAsked) {
            Deeds.report(Deed.FORTUNE_ASKED, player.getMainHandItem(), 1, player);
        }
    }
}
