package com.thenathe.temper.pinnacle.behaviour;

import com.thenathe.temper.mixin.CrossbowItemAccessor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** Quick Charge IV: a crossbow in the off hand reloads itself from the ammunition its owner carries. */
public final class QuickChargePinnacle {
    /** How much longer it takes than by hand. */
    private static final int TIMES_SLOWER = 2;

    private QuickChargePinnacle() {
    }

    /** Called every tick. @return how many ticks it has been loading for, to be passed in again next time */
    public static int reload(Player player, int ticks) {
        ItemStack crossbow = player.getOffhandItem();
        if (!(crossbow.getItem() instanceof CrossbowItem) || CrossbowItem.isCharged(crossbow) || player.isSpectator()
                || player.isUsingItem() && player.getUseItem() == crossbow || !BehaviourPinnacles.has(crossbow, Enchantments.QUICK_CHARGE)
                || player.getProjectile(crossbow).isEmpty()) {
            return 0;
        }
        if (ticks + 1 < CrossbowItem.getChargeDuration(crossbow, player) * TIMES_SLOWER) {
            return ticks + 1;
        }
        if (CrossbowItemAccessor.temper$load(player, crossbow)) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_LOADING_END,
                    player.getSoundSource(), 1.0F, 1.0F);
        }
        return 0;
    }
}
