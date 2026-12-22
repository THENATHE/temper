package com.thenathe.temper.client.mixin;

import com.thenathe.temper.ItemNames;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Hud.class)
public abstract class HudMixin {
    @Shadow
    private ItemStack lastToolHighlight;

    /** The name over the hotbar is put together separately from the one in tooltips. */
    @ModifyVariable(method = "extractSelectedItemName", at = @At("STORE"), ordinal = 0)
    private MutableComponent temper$markName(MutableComponent name) {
        return ItemNames.isMarked(lastToolHighlight) ? Component.empty().append(ItemNames.mark(lastToolHighlight, name)) : name;
    }
}
