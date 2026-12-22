package com.thenathe.temper.mixin;

import com.thenathe.temper.loot.PerkRoll;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LootContext.class)
public abstract class LootContextMixin implements PerkRoll {
    @Unique
    private static final float NOT_ROLLED = -1;

    @Unique
    private float temper$perkRoll = NOT_ROLLED;

    @Shadow
    public abstract ServerLevel getLevel();

    /** Leaves the context's own random numbers alone, which may come from a seed. */
    @Override
    public float temper$perkRoll() {
        if (temper$perkRoll == NOT_ROLLED) {
            temper$perkRoll = getLevel().getRandom().nextFloat();
        }
        return temper$perkRoll;
    }
}
