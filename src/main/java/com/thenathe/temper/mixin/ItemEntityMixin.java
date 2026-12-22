package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.thenathe.temper.durability.MendingPerks;
import net.minecraft.world.entity.item.ItemEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    /** The age at which the game stops counting. */
    @Unique
    private static final int AGELESS = -32768;
    /** The delay of an item nobody can pick up, such as the one the give command shows for a moment. */
    @Unique
    private static final int NEVER_PICKED_UP = 32767;

    @Shadow
    private int pickupDelay;

    /** Only this one look at the age is changed, so an item goes on where it was once the perk is switched off. */
    @ModifyExpressionValue(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/item/ItemEntity;age:I",
            opcode = Opcodes.GETFIELD, ordinal = 0))
    private int temper$stopAging(int age) {
        return pickupDelay != NEVER_PICKED_UP && MendingPerks.neverDespawns((ItemEntity) (Object) this) ? AGELESS : age;
    }

    @ModifyReturnValue(method = "fireImmune", at = @At("RETURN"))
    private boolean temper$surviveLava(boolean immune) {
        return immune || MendingPerks.isLavaProof((ItemEntity) (Object) this);
    }
}
