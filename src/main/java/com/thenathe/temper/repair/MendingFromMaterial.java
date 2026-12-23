package com.thenathe.temper.repair;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.durability.MendingRepair;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * An item with Mending that is held or worn repairs itself from material its owner carries, one piece at a time, once a
 * whole piece's worth of durability is gone.
 */
public final class MendingFromMaterial {
    private static final int TICKS_BETWEEN_CHECKS = 20;

    private MendingFromMaterial() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % TICKS_BETWEEN_CHECKS == 0) {
                server.getPlayerList().getPlayers().forEach(MendingFromMaterial::repairEquipment);
            }
        });
    }

    private static boolean isOn() {
        return TemperConfig.get(Settings.MENDING_FROM_MATERIAL) && TemperConfig.get(Settings.MENDING) != MendingMode.OFF;
    }

    public static void repairEquipment(ServerPlayer player) {
        if (!isOn() || !player.isAlive() || player.isSpectator() || player.hasInfiniteMaterials()) {
            return;
        }
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack item = player.getItemBySlot(slot);
            if (item.isDamaged() && MendingRepair.levelOn(item) > 0) {
                repair(player, item);
            }
        }
    }

    /**
     * Uses a piece at the last moment, for an item that is about to run out of durability. Some materials restore all of
     * it, so there is no earlier time at which none of the piece would be wasted.
     */
    public static boolean saveFromBreaking(ServerPlayer player, ItemStack item, int newDamage) {
        if (newDamage < item.getMaxDamage() || !isOn() || player.hasInfiniteMaterials() || MendingRepair.levelOn(item) == 0) {
            return false;
        }
        int before = item.getDamageValue();
        item.setDamageValue(item.getMaxDamage());
        if (repair(player, item)) {
            return true;
        }
        item.setDamageValue(before);
        return false;
    }

    private static boolean repair(ServerPlayer player, ItemStack item) {
        Optional<CarriedMaterial.Piece> piece = CarriedMaterial.find(player, item, option -> isDue(item, option));
        piece.ifPresent(found -> {
            found.material().shrink(1);
            CarriedMaterial.restore(player, item, RepairMath.perUnit(item.getMaxDamage(), found.option().units()));
            player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.25F, 1.6F);
        });
        return piece.isPresent();
    }

    /** Wings stop with one point left and never lose it, so that has to count as worn out. */
    private static boolean isDue(ItemStack item, RepairOption option) {
        return item.nextDamageWillBreak() || item.getDamageValue() >= RepairMath.perUnit(item.getMaxDamage(), option.units());
    }
}
