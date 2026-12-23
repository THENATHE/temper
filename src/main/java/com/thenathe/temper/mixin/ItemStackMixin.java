package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.thenathe.temper.ItemNames;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.durability.WolfArmor;
import com.thenathe.temper.history.HistoryKeeper;
import com.thenathe.temper.leveling.ProgressEvents;
import com.thenathe.temper.loot.LootEnchantments;
import com.thenathe.temper.repair.MendingFromMaterial;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Progress from wear, items that stay when broken, and what a broken item no longer does. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Unique
    private static final float BARE_HAND_SPEED = 1.0F;

    @Unique
    private ItemStack temper$self() {
        return (ItemStack) (Object) this;
    }

    @Inject(method = "processDurabilityChange", at = @At("HEAD"), cancellable = true)
    private void temper$earnProgress(int amount, ServerLevel level, @Nullable ServerPlayer player, CallbackInfoReturnable<Integer> callback) {
        ItemStack stack = temper$self();
        if (!stack.isDamageableItem()) {
            return;
        }
        ProgressEvents.onWear(stack, amount, player);
        if (amount > 0 && BrokenItems.isBroken(stack)) {
            callback.setReturnValue(0);
        }
    }

    /** Everything about durability asks this first: wear, the bar, cracks, repairs and whether the item is broken. */
    @ModifyReturnValue(method = "isDamageableItem", at = @At("RETURN"))
    private boolean temper$spareWolfArmor(boolean damageable) {
        return damageable && !WolfArmor.neverWears(temper$self());
    }

    @WrapOperation(method = "applyDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void temper$stayWhenBroken(ItemStack stack, int amount, Operation<Void> original) {
        if (!BrokenItems.staysWhenBroken(stack)) {
            original.call(stack, amount);
        } else {
            HistoryKeeper.noteBreak(stack);
        }
    }

    /** An item that Mending can repair from carried material doesn't have to break for it. */
    @Inject(method = "applyDamage", at = @At("HEAD"), cancellable = true)
    private void temper$repairBeforeBreaking(int newDamage, @Nullable ServerPlayer player, Consumer<ItemStack> onBreak, CallbackInfo callback) {
        if (player != null && MendingFromMaterial.saveFromBreaking(player, temper$self(), newDamage)) {
            callback.cancel();
        }
    }

    /**
     * The game calls an item without durability malformed, and gives back nothing when one is taken out of a bundle or
     * a shulker box. This doesn't depend on the settings, so items that broke earlier are never lost.
     */
    @ModifyExpressionValue(method = "validateStrict", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isBroken()Z"))
    private static boolean temper$acceptBroken(boolean broken) {
        return false;
    }

    @Inject(method = "enchant", at = @At("HEAD"), cancellable = true)
    private void temper$refuseDisabled(Holder<Enchantment> enchantment, int level, CallbackInfo callback) {
        if (DisabledEnchantments.isDisabled(enchantment)) {
            callback.cancel();
        }
    }

    @ModifyVariable(method = "enchant", at = @At("HEAD"), argsOnly = true)
    private int temper$startingLevel(int level, Holder<Enchantment> enchantment) {
        return LootEnchantments.levelWhenApplied(temper$self(), enchantment, level);
    }

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void temper$refuseUse(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> callback) {
        if (BrokenItems.refusesUse(temper$self())) {
            callback.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void temper$refuseUseOn(UseOnContext context, CallbackInfoReturnable<InteractionResult> callback) {
        if (BrokenItems.refusesUse(temper$self())) {
            callback.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void temper$mineByHand(BlockState state, CallbackInfoReturnable<Float> callback) {
        if (BrokenItems.isBroken(temper$self())) {
            callback.setReturnValue(BARE_HAND_SPEED);
        }
    }

    @Inject(method = "isCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void temper$dropAsByHand(BlockState state, CallbackInfoReturnable<Boolean> callback) {
        if (BrokenItems.isBroken(temper$self())) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "mineBlock", at = @At("HEAD"), cancellable = true)
    private void temper$skipMining(Level level, BlockState state, BlockPos pos, Player owner, CallbackInfo callback) {
        if (BrokenItems.isBroken(temper$self())) {
            callback.cancel();
        }
    }

    /** Only what the tooltip lists; the game itself never applies the attributes of a broken item. */
    @Inject(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Lorg/apache/commons/lang3/function/TriConsumer;)V",
            at = @At("HEAD"), cancellable = true)
    private void temper$hideAttributes(CallbackInfo callback) {
        if (BrokenItems.isBroken(temper$self())) {
            callback.cancel();
        }
    }

    @ModifyReturnValue(method = "getStyledHoverName", at = @At("RETURN"))
    private Component temper$markName(Component name) {
        return ItemNames.mark(temper$self(), name);
    }

    @ModifyReturnValue(method = "getDisplayName", at = @At("RETURN"))
    private Component temper$markNameInChat(Component name) {
        return ItemNames.mark(temper$self(), name);
    }
}
