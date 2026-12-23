package com.thenathe.temper.mixin;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.trident.ReturnsToSlot;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Loyalty brings a trident back out of the void, and into the slot or hand it was thrown from. */
@Mixin(ThrownTrident.class)
public abstract class ThrownTridentMixin extends AbstractArrow implements ReturnsToSlot {
    /** How far below the world it turns round. The game removes it at 64. */
    @Unique
    private static final int TURNING_DEPTH = 8;
    @Unique
    private static final int NO_SLOT = -1;
    @Unique
    private static final String SLOT_KEY = "temper:slot";

    @Shadow
    @Final
    private static EntityDataAccessor<Byte> ID_LOYALTY;
    @Shadow
    private boolean dealtDamage;

    @Unique
    private int temper$slot = NO_SLOT;

    protected ThrownTridentMixin(EntityType<? extends AbstractArrow> type, Level level) {
        super(type, level);
    }

    @Shadow
    private boolean isAcceptibleReturnOwner() {
        throw new AssertionError();
    }

    @Override
    public void temper$setSlot(int slot) {
        temper$slot = slot;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void temper$turnRoundInTheVoid(CallbackInfo callback) {
        if (level().isClientSide() || dealtDamage || getY() >= level().getMinY() - TURNING_DEPTH) {
            return;
        }
        if (entityData.get(ID_LOYALTY) > 0 && TemperConfig.get(Settings.LOYALTY_RETURNS_FROM_VOID) && isAcceptibleReturnOwner()) {
            // The game then treats it as having hit something. Its fall has to end here, or a weak Loyalty is too slow to turn it.
            dealtDamage = true;
            setDeltaMovement(Vec3.ZERO);
            needsSync = true;
        }
    }

    @Override
    public boolean temper$fitsItsSlot(Player player) {
        boolean returning = isNoPhysics() && pickup == AbstractArrow.Pickup.ALLOWED && ownedBy(player);
        return returning && temper$slot != NO_SLOT && TemperConfig.get(Settings.LOYALTY_RETURNS_TO_SLOT)
                && player.getInventory().getItem(temper$slot).isEmpty();
    }

    /** If something else is in that slot by now, the trident goes wherever the game puts it. */
    @Inject(method = "tryPickup", at = @At("HEAD"), cancellable = true)
    private void temper$returnToSlot(Player player, CallbackInfoReturnable<Boolean> callback) {
        if (temper$fitsItsSlot(player)) {
            ItemStack trident = getPickupItem();
            trident.setPopTime(5);
            player.getInventory().setItem(temper$slot, trident);
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void temper$saveSlot(ValueOutput output, CallbackInfo callback) {
        if (temper$slot != NO_SLOT) {
            output.putInt(SLOT_KEY, temper$slot);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void temper$readSlot(ValueInput input, CallbackInfo callback) {
        int slot = input.getIntOr(SLOT_KEY, NO_SLOT);
        boolean isHand = Inventory.isHotbarSlot(slot) || slot == Inventory.SLOT_OFFHAND;
        temper$slot = isHand ? slot : NO_SLOT;
    }
}
