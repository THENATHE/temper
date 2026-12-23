package com.thenathe.temper.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.thenathe.temper.client.AnvilPriorWork;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilScreen.class)
public abstract class AnvilScreenMixin extends AbstractContainerScreen<AnvilMenu> {
    private AnvilScreenMixin(AnvilMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    /** Shows the price where the game would say "Too Expensive!". A stack is still refused, so it keeps the message. */
    @ModifyExpressionValue(method = "extractLabels", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;hasInfiniteMaterials()Z"))
    private boolean temper$showAnyPrice(boolean unlimited) {
        return unlimited || !TemperConfig.get(Settings.TOO_EXPENSIVE) && menu.getSlot(AnvilMenu.INPUT_SLOT).getItem().getCount() == 1;
    }

    @Inject(method = "extractLabels", at = @At("TAIL"))
    private void temper$explainPrice(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        AnvilPriorWork.draw(menu, graphics);
    }
}
