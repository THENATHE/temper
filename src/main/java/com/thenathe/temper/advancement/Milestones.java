package com.thenathe.temper.advancement;

import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.leveling.ItemProgress.LevelUp;
import com.thenathe.temper.network.TemperNetworking;
import com.thenathe.temper.network.TemperNetworking.Feedback;
import com.thenathe.temper.pinnacle.Pinnacle;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Moments in the life of an item that its owner hears about, and that advancements ask for. */
public final class Milestones {
    private Milestones() {
    }

    /** @param item the item as it is now, with its new levels */
    public static void leveledUp(ServerPlayer player, ItemStack item, List<LevelUp> levelUps) {
        if (levelUps.isEmpty()) {
            return;
        }
        for (LevelUp levelUp : levelUps) {
            TemperNetworking.sendLevelUp(player, levelUp, item);
            TemperTriggers.LEVELED_UP.trigger(player, levelUp.level());
            if (levelUp.level() >= levelUp.enchantment().value().getMaxLevel()) {
                TemperTriggers.MAXIMUM.trigger(player, levelUp.level());
            }
        }
        // What just gained a level had one to gain, so the item can't have been ready before.
        becameReady(player, item, false);
    }

    public static boolean isReady(ServerPlayer player, ItemStack item) {
        return Pinnacle.isReady(item, player.registryAccess());
    }

    /** @param wasReady whether the item was ready for a pinnacle upgrade before whatever just happened to it */
    public static void becameReady(ServerPlayer player, ItemStack item, boolean wasReady) {
        if (!wasReady && isReady(player, item)) {
            TemperNetworking.sendFeedback(player, Feedback.READY, item);
            TemperTriggers.READY_ITEM.trigger(player, 1);
        }
    }

    public static void repaired(ServerPlayer player, ItemStack item, boolean wasBroken) {
        boolean restored = wasBroken && !BrokenItems.isBroken(item);
        TemperNetworking.sendFeedback(player, restored ? Feedback.RESTORED : Feedback.REPAIRED, item);
        if (restored) {
            TemperTriggers.REPAIRED_BROKEN.trigger(player, 1);
        }
    }
}
