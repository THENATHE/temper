package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.station.Salvage;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SelectableRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The choices of {@link Salvage}. */
@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuMixin {
    @Shadow
    private SelectableRecipe.SingleInputSet<StonecutterRecipe> recipesForInput;
    @Shadow
    private ItemStack input;
    @Shadow
    @Final
    private Slot inputSlot;

    /** The game only looks again when another kind of item goes in, but what a tool is worth depends on its wear. */
    @Inject(method = "slotsChanged", at = @At("HEAD"))
    private void temper$noticeOtherWear(Container container, CallbackInfo callback) {
        ItemStack now = inputSlot.getItem();
        if (now.isDamageableItem() && !ItemStack.isSameItemSameComponents(now, input)) {
            input = ItemStack.EMPTY;
        }
    }

    @Inject(method = "setupRecipeList", at = @At("TAIL"))
    private void temper$offerSalvage(ItemStack item, CallbackInfo callback) {
        recipesForInput = Salvage.addTo(recipesForInput, item);
    }

    @WrapOperation(method = "quickMoveStack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/SelectableRecipe$SingleInputSet;acceptsInput(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean temper$takeSalvage(SelectableRecipe.SingleInputSet<StonecutterRecipe> recipes, ItemStack stack, Operation<Boolean> original) {
        return original.call(recipes, stack) || !Salvage.yields(stack).isEmpty();
    }
}
