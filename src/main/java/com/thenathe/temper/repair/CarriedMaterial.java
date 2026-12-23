package com.thenathe.temper.repair;

import com.thenathe.temper.advancement.Milestones;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.history.HistoryKeeper;
import com.thenathe.temper.leveling.ItemProgress;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Repairs away from an anvil, with material the player carries. What fits, and how far it goes, is up to {@link RepairTable}. */
final class CarriedMaterial {
    /** A stack in the player's inventory that repairs an item, and the rule that says so. */
    record Piece(ItemStack material, RepairOption option) {
    }

    private CarriedMaterial() {
    }

    static Optional<Piece> find(Player player, ItemStack item, Predicate<RepairOption> wanted) {
        for (RepairOption option : RepairTable.optionsFor(item)) {
            if (!wanted.test(option)) {
                continue;
            }
            for (ItemStack carried : player.getInventory()) {
                if (carried != item && !carried.isEmpty() && carried.is(option.materials())) {
                    return Optional.of(new Piece(carried, option));
                }
            }
        }
        return Optional.empty();
    }

    /** Takes wear off the item, however broken it is. Mending learns from it as from a repair in an anvil. */
    static void restore(ServerPlayer player, ItemStack item, int durability) {
        boolean wasBroken = BrokenItems.isBroken(item);
        int restored = Math.min(durability, item.getDamageValue());
        item.setDamageValue(item.getDamageValue() - restored);
        HistoryKeeper.noteRepair(item);
        Milestones.repaired(player, item, wasBroken);
        Milestones.leveledUp(player, item, ItemProgress.addRepair(item, restored));
    }
}
