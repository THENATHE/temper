package com.thenathe.temper.deeds;

import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.leveling.AnimalArmorProgress;
import com.thenathe.temper.leveling.ProgressEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Turns deeds into progress. How much, and whether deeds count at all, is up to {@link DeedRules} and the settings. */
public final class Deeds {
    private Deeds() {
    }

    public static void register() {
        CombatDeeds.register();
        MiningDeeds.register();
        MovementDeeds.register();
    }

    /**
     * Something was done with an item, or while wearing it.
     *
     * @param times how often it counts
     */
    public static void report(Deed deed, ItemStack stack, int times, LivingEntity doer) {
        ServerPlayer player = doer instanceof ServerPlayer self ? self : AnimalArmorProgress.keeper(doer);
        boolean creative = doer instanceof Player && player != null && player.hasInfiniteMaterials();
        if (times > 0 && !creative && !stack.isEmpty() && !BrokenItems.isBroken(stack)) {
            ProgressEvents.earn(deed, stack, times, player);
        }
    }
}
