package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.repair.RepairMath;
import com.thenathe.temper.repair.RepairOption;
import com.thenathe.temper.repair.RepairTable;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Free repairs with materials, free renames, no books, and the levelling rules for combining two items. */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Shadow
    @Final
    private DataSlot cost;
    @Shadow
    private boolean onlyRenaming;

    /** Whether the game's own rules worked out the result, rather than another mod in their place. */
    @Unique
    private boolean temper$byGameRules;
    /** The material being repaired with, or null if this isn't such a repair. */
    @Unique
    private @Nullable RepairOption temper$repair;
    @Unique
    private boolean temper$free;
    @Unique
    private boolean temper$sparesAnvil;
    @Unique
    private boolean temper$renamedOnly;

    protected AnvilMenuMixin(@Nullable MenuType<?> type, int containerId, Inventory inventory, ContainerLevelAccess access,
            ItemCombinerMenuSlotDefinition slots) {
        super(type, containerId, inventory, access, slots);
    }

    @WrapMethod(method = "createResult")
    private void temper$adjustResult(Operation<Void> original) {
        temper$byGameRules = false;
        temper$repair = null;
        temper$free = false;
        temper$sparesAnvil = false;
        original.call();

        ItemStack result = resultSlots.getItem(0);
        if (!temper$byGameRules || result.isEmpty()) {
            return;
        }
        ItemStack input = inputSlots.getItem(0);
        ItemStack addition = inputSlots.getItem(1);
        boolean freeRenames = TemperConfig.get(Settings.FREE_RENAMES);
        if (temper$repair != null) {
            boolean renamed = !input.getHoverName().equals(result.getHoverName());
            cost.set(renamed && !freeRenames ? 1 : 0);
            result.set(DataComponents.REPAIR_COST, input.getOrDefault(DataComponents.REPAIR_COST, 0));
        } else if (onlyRenaming && freeRenames) {
            cost.set(0);
            temper$sparesAnvil = true;
        } else if (!addition.isEmpty() && !addition.has(DataComponents.STORED_ENCHANTMENTS)) {
            ItemProgress.combine(input, addition, result);
        }
        temper$free = cost.get() == 0;
    }

    @Inject(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;canStoreEnchantments(Lnet/minecraft/world/item/ItemStack;)Z"))
    private void temper$noticeGameRules(CallbackInfo callback) {
        temper$byGameRules = true;
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isValidRepairItem(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean temper$findMaterial(ItemStack input, ItemStack addition, Operation<Boolean> original) {
        if (!TemperConfig.get(Settings.MATERIAL_REPAIR)) {
            return original.call(input, addition);
        }
        temper$repair = RepairTable.find(input, addition).orElse(null);
        return temper$repair != null;
    }

    /** The game divides this by four to get what one unit restores. */
    @ModifyExpressionValue(method = "createResult", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getMaxDamage()I", ordinal = 0),
            @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getMaxDamage()I", ordinal = 1)})
    private int temper$shareOfRepair(int maxDamage) {
        return temper$repair == null ? maxDamage : RepairMath.perUnit(maxDamage, temper$repair.units()) * 4;
    }

    /** Past repairs can't make a free one "too expensive". */
    @ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE", target = "Ljava/lang/Math;clamp(JII)I"))
    private int temper$priceOfRepair(int price) {
        return temper$repair == null ? price : 1;
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;has(Lnet/minecraft/core/component/DataComponentType;)Z", ordinal = 0))
    private boolean temper$refuseBooks(ItemStack addition, DataComponentType<?> type, Operation<Boolean> original) {
        return original.call(addition, type) && !TemperConfig.get(Settings.NO_ANVIL_BOOKS);
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;canEnchant(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean temper$allowWider(Enchantment enchantment, ItemStack input, Operation<Boolean> original,
            @Local Object2IntMap.Entry<Holder<Enchantment>> entry) {
        return original.call(enchantment, input) || WiderEnchantments.isOnlyAcceptedHere(input, entry.getKey());
    }

    /**
     * Two equal levels no longer make the next one; their progress is added together instead. Reading the first item's
     * level as one lower does that, because the game then sees unequal levels and keeps the higher.
     */
    @ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/ItemEnchantments$Mutable;getLevel(Lnet/minecraft/core/Holder;)I"))
    private int temper$keepEqualLevel(int current, @Local Object2IntMap.Entry<Holder<Enchantment>> entry) {
        boolean equal = current == entry.getIntValue();
        return equal && !entry.getKey().is(TemperTags.KEEPS_VANILLA_LEVELS) ? current - 1 : current;
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void temper$allowFree(Player player, boolean hasItem, CallbackInfoReturnable<Boolean> callback) {
        if (temper$free && hasItem) {
            callback.setReturnValue(true);
        }
    }

    /** Taking the items out works out a new, empty result, so what the job was has to be remembered first. */
    @WrapMethod(method = "onTake")
    private void temper$rememberJob(Player player, ItemStack carried, Operation<Void> original) {
        temper$renamedOnly = temper$sparesAnvil;
        original.call(player, carried);
        temper$renamedOnly = false;
    }

    @WrapOperation(method = "onTake", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/ContainerLevelAccess;execute(Ljava/util/function/BiConsumer;)V"))
    private void temper$spareAnvil(ContainerLevelAccess access, BiConsumer<Level, BlockPos> wearDown, Operation<Void> original) {
        if (temper$renamedOnly) {
            access.execute((level, pos) -> level.levelEvent(LevelEvent.SOUND_ANVIL_USED, pos, 0));
        } else {
            original.call(access, wearDown);
        }
    }
}
