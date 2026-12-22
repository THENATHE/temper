package com.thenathe.temper.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.thenathe.temper.client.PinnacleSmithing;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.SmithingMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SmithingScreen.class)
public abstract class SmithingScreenMixin extends AbstractContainerScreen<SmithingMenu> {
    private SmithingScreenMixin(SmithingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void temper$drawPrice(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        PinnacleSmithing.drawPrice(menu, graphics, leftPos, topPos);
    }

    @ModifyExpressionValue(method = "extractErrorTooltip", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/gui/screens/inventory/SmithingScreen;ERROR_TOOLTIP:Lnet/minecraft/network/chat/Component;"))
    private Component temper$explainProblem(Component message) {
        return PinnacleSmithing.explain(menu, message);
    }
}
