package com.thenathe.temper.deeds;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.leveling.ProgressEvents;
import com.thenathe.temper.leveling.ProgressSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Turns deeds into progress, where the settings say that deeds count. */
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
        boolean creative = doer instanceof Player player && player.hasInfiniteMaterials();
        if (TemperConfig.get(Settings.PROGRESS_SOURCE) == ProgressSource.WEAR || creative || stack.isEmpty() || BrokenItems.isBroken(stack)) {
            return;
        }
        ProgressEvents.earn(stack, enchantment -> DeedRules.points(enchantment, deed) * times, doer instanceof ServerPlayer player ? player : null);
    }
}
