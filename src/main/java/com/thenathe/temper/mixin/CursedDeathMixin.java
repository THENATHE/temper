package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.thenathe.temper.curse.WornCurses;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** Armour with Curse of Binding stays on a player who dies. Graves and the like take the items in the middle of this method. */
@Mixin(Player.class)
public abstract class CursedDeathMixin {
    @WrapMethod(method = "dropEquipment")
    private void temper$keepBoundArmor(ServerLevel level, Operation<Void> original) {
        Player player = (Player) (Object) this;
        Map<EquipmentSlot, ItemStack> kept = WornCurses.setAside(player);
        try {
            original.call(level);
        } finally {
            WornCurses.putBack(player, kept);
        }
    }
}
