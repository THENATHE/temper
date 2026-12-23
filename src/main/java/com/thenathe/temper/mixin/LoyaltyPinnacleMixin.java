package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.thenathe.temper.pinnacle.behaviour.LoyaltyPinnacle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownTrident.class)
public abstract class LoyaltyPinnacleMixin implements LoyaltyPinnacle.Carrier {
    @Unique
    private final List<Entity> temper$carried = new ArrayList<>();

    @Override
    public void temper$carry(List<Entity> drops) {
        temper$carried.addAll(drops);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void temper$takeDropsAlong(CallbackInfo callback) {
        ThrownTrident trident = (ThrownTrident) (Object) this;
        if (!temper$carried.isEmpty() && trident.isNoPhysics() && !trident.isRemoved()) {
            temper$moveDrops(trident.position(), trident.getDeltaMovement());
        }
    }

    /** They would fly on past whoever catches the trident. */
    @WrapMethod(method = "tryPickup")
    private boolean temper$handOver(Player player, Operation<Boolean> original) {
        boolean pickedUp = original.call(player);
        if (pickedUp && !temper$carried.isEmpty()) {
            temper$moveDrops(player.position(), Vec3.ZERO);
            for (Entity drop : temper$carried) {
                if (drop instanceof ItemEntity item) {
                    item.setNoPickUpDelay();
                }
            }
            temper$carried.clear();
        }
        return pickedUp;
    }

    @Unique
    private void temper$moveDrops(Vec3 position, Vec3 movement) {
        temper$carried.removeIf(drop -> drop.isRemoved() || drop.level() != ((ThrownTrident) (Object) this).level());
        for (Entity drop : temper$carried) {
            drop.setPos(position);
            drop.setDeltaMovement(movement);
            drop.needsSync = true;
        }
    }
}
