package com.thenathe.temper.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.advancement.Milestones;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.history.HistoryKeeper;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.repair.AnvilPrices;
import com.thenathe.temper.repair.PriorWork;
import com.thenathe.temper.repair.RepairMath;
import com.thenathe.temper.repair.RepairOption;
import com.thenathe.temper.repair.RepairTable;
import com.thenathe.temper.station.ScrapReset;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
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

/** Free repairs with materials, free renames, netherite scrap, no books, and the levelling rules for combining two items. */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu implements PriorWork {
    @Shadow
    @Final
    private DataSlot cost;
    @Shadow
    private boolean onlyRenaming;
    @Shadow
    private int repairItemCountCost;
    @Shadow
    private @Nullable String itemName;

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
    /** What the second item brings that something on the first excludes, with its levels. It goes on at rest. */
    @Unique
    private final Map<ResourceKey<Enchantment>, Integer> temper$setAside = new HashMap<>();
    /** Levels that Mending gained from this repair, told to the player once the item is taken. */
    @Unique
    private List<ItemProgress.LevelUp> temper$grown = List.of();
    /** What the last job makes, or empty if the game or another mod decided that alone. */
    @Unique
    private ItemStack temper$result = ItemStack.EMPTY;
    /** Levels of the price that come from earlier anvil work. */
    @Unique
    private int temper$priorWork;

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
        temper$setAside.clear();
        temper$grown = List.of();
        temper$result = ItemStack.EMPTY;
        temper$priorWork = 0;
        original.call();
        temper$notePriorWork();

        ItemStack result = resultSlots.getItem(0);
        ItemStack input = inputSlots.getItem(0);
        ItemStack addition = inputSlots.getItem(1);
        if (result.isEmpty() && ScrapReset.isOn() && ScrapReset.applies(input, addition)) {
            temper$clearCost(input);
            return;
        }
        if (!temper$byGameRules || result.isEmpty()) {
            return;
        }
        boolean freeRenames = TemperConfig.get(Settings.FREE_RENAMES);
        if (temper$repair != null) {
            boolean renamed = !input.getHoverName().equals(result.getHoverName());
            cost.set(renamed && !freeRenames ? 1 : 0);
            result.set(DataComponents.REPAIR_COST, input.getOrDefault(DataComponents.REPAIR_COST, 0));
        } else if (onlyRenaming) {
            // The second item stays in the anvil, so nothing of it may go onto the result.
            if (freeRenames) {
                cost.set(0);
                temper$sparesAnvil = true;
            } else if (TemperConfig.get(Settings.PRICE_BY_RESULT)) {
                cost.set(1);
            }
        } else if (addition.has(DataComponents.STORED_ENCHANTMENTS)) {
            temper$setAside.forEach((enchantment, level) -> EnchantmentSwaps.rest(result, enchantment, level));
            if (temper$changesNothing(input, result)) {
                resultSlots.setItem(0, ItemStack.EMPTY);
                cost.set(0);
                broadcastChanges();
                return;
            }
        } else if (!addition.isEmpty()) {
            ItemProgress.combine(input, addition, result, temper$setAside.keySet(), player.registryAccess());
            EnchantmentSwaps.wake(result, player.registryAccess());
        }
        if (temper$pricedByResult(addition) && !onlyRenaming) {
            result.set(DataComponents.REPAIR_COST, input.getOrDefault(DataComponents.REPAIR_COST, 0));
        }
        temper$free = cost.get() == 0;
        if (!addition.isEmpty()) {
            temper$grown = ItemProgress.addRepair(result, input.getDamageValue() - result.getDamageValue());
        }
        HistoryKeeper.noteAnvil(input, result, player);
        temper$result = result.copy();
    }

    /** A book that adds nothing the item lacks would only cost levels and the book. */
    @Unique
    private static boolean temper$changesNothing(ItemStack input, ItemStack result) {
        ItemStack compared = result.copy();
        compared.set(DataComponents.REPAIR_COST, input.get(DataComponents.REPAIR_COST));
        return ItemStack.isSameItemSameComponents(input, compared);
    }

    /** A new name goes on as well, like with any other job. The game takes the levels and one scrap when the item is taken. */
    @Unique
    private void temper$clearCost(ItemStack input) {
        ItemStack result = ScrapReset.clear(input);
        if (StringUtil.isBlank(itemName)) {
            // Null until the player's game has sent the name that its screen shows.
            if (itemName != null) {
                result.remove(DataComponents.CUSTOM_NAME);
            }
        } else if (!itemName.equals(input.getHoverName().getString())) {
            result.set(DataComponents.CUSTOM_NAME, Component.literal(itemName));
        }
        boolean renamed = !input.getHoverName().equals(result.getHoverName());
        int price = TemperConfig.get(Settings.SCRAP_ANVIL_COST) + (renamed && !TemperConfig.get(Settings.FREE_RENAMES) ? 1 : 0);
        // The anvil's screen calls anything above 39 too expensive.
        cost.set(Math.min(price, 39));
        temper$free = cost.get() == 0;
        repairItemCountCost = 1;
        onlyRenaming = false;
        HistoryKeeper.noteAnvil(input, result, player);
        resultSlots.setItem(0, result);
        broadcastChanges();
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
    private int temper$priceOfRepair(int price, @Local ItemEnchantments.Mutable enchantments) {
        if (temper$repair != null) {
            return 1;
        }
        ItemStack input = inputSlots.getItem(0);
        ItemStack addition = inputSlots.getItem(1);
        if (temper$pricedByResult(addition)) {
            int forName = temper$isRenamed(input) && !TemperConfig.get(Settings.FREE_RENAMES) ? 1 : 0;
            return AnvilPrices.byResult(enchantments.toImmutable(), input, addition, temper$setAside, player.registryAccess()) + forName;
        }
        return Math.min(price, AnvilPrices.HIGHEST);
    }

    /** Not for a stack, which has to keep the price the game refuses it with. */
    @Unique
    private boolean temper$pricedByResult(ItemStack addition) {
        return TemperConfig.get(Settings.PRICE_BY_RESULT) && temper$repair == null && !addition.isEmpty()
                && inputSlots.getItem(0).getCount() == 1;
    }

    @Unique
    private boolean temper$isRenamed(ItemStack input) {
        return StringUtil.isBlank(itemName) ? input.has(DataComponents.CUSTOM_NAME) : !itemName.equals(input.getHoverName().getString());
    }

    /**
     * Lets work of 40 levels and more through, by the same question that lets it through in creative mode. A stack stays
     * refused: the game puts its price at 40 because one book would otherwise enchant all of it.
     */
    @ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;hasInfiniteMaterials()Z", ordinal = 1))
    private boolean temper$liftLimit(boolean unlimited) {
        return unlimited || !TemperConfig.get(Settings.TOO_EXPENSIVE) && inputSlots.getItem(0).getCount() == 1;
    }

    @Unique
    private void temper$notePriorWork() {
        boolean charged = temper$byGameRules && temper$repair == null && !onlyRenaming && cost.get() > 0;
        if (charged && !temper$pricedByResult(inputSlots.getItem(1))) {
            temper$priorWork = AnvilPrices.priorWork(inputSlots.getItem(0), inputSlots.getItem(1));
        }
    }

    @Override
    public int temper$priorWork() {
        return temper$priorWork;
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;has(Lnet/minecraft/core/component/DataComponentType;)Z", ordinal = 0))
    private boolean temper$refuseBooks(ItemStack addition, DataComponentType<?> type, Operation<Boolean> original) {
        return original.call(addition, type) && !TemperConfig.get(Settings.ANVILS_REFUSE_BOOKS);
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;canEnchant(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean temper$allowWider(Enchantment enchantment, ItemStack input, Operation<Boolean> original,
            @Local Object2IntMap.Entry<Holder<Enchantment>> entry) {
        boolean hasRoom = temper$rivalsSwitchedOff(entry.getKey()).allMatch(other -> EnchantmentSwaps.canShareItem(entry.getKey(), other));
        return hasRoom && (original.call(enchantment, input) || WiderEnchantments.isOnlyAcceptedHere(input, entry.getKey()));
    }

    /** What the player switched off on the first item still has its place there, but the game doesn't see it. */
    @Unique
    private Stream<Holder<Enchantment>> temper$rivalsSwitchedOff(Holder<Enchantment> enchantment) {
        return EnchantmentSwaps.switchedOff(inputSlots.getItem(0), player.registryAccess()).keySet().stream()
                .filter(other -> !other.equals(enchantment) && !Enchantment.areCompatible(enchantment, other));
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

    /** What excludes each other can still share an item, so the game mustn't refuse it. A book never holds any at rest. */
    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;areCompatible(Lnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;)Z"))
    private boolean temper$letShareItem(Holder<Enchantment> enchantment, Holder<Enchantment> other, Operation<Boolean> original) {
        return original.call(enchantment, other)
                || !inputSlots.getItem(0).is(Items.ENCHANTED_BOOK) && EnchantmentSwaps.canShareItem(enchantment, other);
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/ItemEnchantments$Mutable;set(Lnet/minecraft/core/Holder;I)V"))
    private void temper$setAsideExcluded(ItemEnchantments.Mutable enchantments, Holder<Enchantment> enchantment, int level, Operation<Void> original) {
        boolean excluded = enchantments.keySet().stream()
                .anyMatch(other -> !other.equals(enchantment) && !Enchantment.areCompatible(enchantment, other))
                || temper$rivalsSwitchedOff(enchantment).findAny().isPresent();
        if (excluded) {
            enchantment.unwrapKey().ifPresent(key -> temper$setAside.put(key, level));
        } else {
            // The game caps levels at the maximum here, which would undo a pinnacle upgrade of the first item.
            original.call(enchantments, enchantment, Math.max(level, enchantments.getLevel(enchantment)));
        }
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void temper$allowFree(Player player, boolean hasItem, CallbackInfoReturnable<Boolean> callback) {
        if (temper$free && hasItem) {
            callback.setReturnValue(true);
        }
    }

    /** The item taken is an empty stack by now if it went straight into the inventory, so this looks at what the job was. */
    @Unique
    private void temper$tellOwner(ServerPlayer player) {
        ItemStack input = inputSlots.getItem(0);
        ItemStack result = temper$result;
        if (result.isEmpty()) {
            return;
        }
        if (result.getDamageValue() < input.getDamageValue()) {
            Milestones.repaired(player, result, BrokenItems.isBroken(input));
        }
        if (temper$grown.isEmpty()) {
            Milestones.becameReady(player, result, Milestones.isReady(player, input));
        } else {
            Milestones.leveledUp(player, result, temper$grown);
        }
    }

    /** Taking the items out works out a new, empty result, so what the job was has to be remembered first. */
    @WrapMethod(method = "onTake")
    private void temper$rememberJob(Player player, ItemStack carried, Operation<Void> original) {
        temper$renamedOnly = temper$sparesAnvil;
        if (player instanceof ServerPlayer serverPlayer) {
            temper$tellOwner(serverPlayer);
        }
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
