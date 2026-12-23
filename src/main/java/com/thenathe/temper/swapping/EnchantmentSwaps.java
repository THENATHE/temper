package com.thenathe.temper.swapping;

import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.EnchantmentOrder;
import com.thenathe.temper.Temper;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.advancement.TemperTriggers;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.history.HistoryKeeper;
import com.thenathe.temper.swapping.SwapRules.Arrangement;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Puts enchantments at rest on items and swaps them with active ones. */
public final class EnchantmentSwaps {
    /** Stands for the held item where a slot number is asked for. */
    public static final int HELD = -1;

    private static final SwapRules.Traits<Holder<Enchantment>> TRAITS = new SwapRules.Traits<>() {
        @Override
        public boolean areCompatible(Holder<Enchantment> first, Holder<Enchantment> second) {
            return !excludeEachOther(first, second);
        }

        @Override
        public boolean mayRest(Holder<Enchantment> enchantment) {
            return !enchantment.is(EnchantmentTags.CURSE);
        }

        @Override
        public boolean mayWake(Holder<Enchantment> enchantment) {
            return !DisabledEnchantments.isDisabled(enchantment);
        }
    };

    private EnchantmentSwaps() {
    }

    public static boolean areOn() {
        return TemperConfig.get(Settings.SWAPPABLE_ENCHANTMENTS);
    }

    /** Whether only one of them can be active. Unlike the game's question, this doesn't change when one is switched off. */
    private static boolean excludeEachOther(Holder<Enchantment> first, Holder<Enchantment> second) {
        return !first.equals(second) && !WiderEnchantments.isMendingWithInfinity(first, second)
                && (first.value().exclusiveSet().contains(second) || second.value().exclusiveSet().contains(first));
    }

    /** Whether an item can have both although they exclude each other, with one of them at rest. */
    public static boolean canShareItem(Holder<Enchantment> first, Holder<Enchantment> second) {
        return areOn() && TRAITS.mayRest(first) && TRAITS.mayRest(second);
    }

    /** Resting enchantments the player can make active, in the order tooltips list them. */
    public static List<Holder<Enchantment>> choices(ItemStack stack, HolderLookup.Provider registries) {
        if (!areOn() || !stack.has(TemperComponents.RESTING_ENCHANTMENTS)) {
            return List.of();
        }
        Arrangement<Holder<Enchantment>> now = arrangement(stack, registries);
        return now.resting().keySet().stream().filter(enchantment -> SwapRules.activate(now, enchantment, TRAITS).isPresent()).toList();
    }

    /** What would be put to rest if this one were made active. */
    public static List<Holder<Enchantment>> excludedBy(ItemStack stack, Holder<Enchantment> enchantment, HolderLookup.Provider registries) {
        return SwapRules.excludedBy(enchantment, arrangement(stack, registries).active(), TRAITS);
    }

    /** Resting enchantments with their levels. Any that this world doesn't know are left out. */
    public static Map<Holder<Enchantment>, Integer> resting(ItemStack stack, HolderLookup.Provider registries) {
        RestingEnchantments resting = RestingEnchantments.on(stack);
        Map<Holder<Enchantment>, Integer> levels = new LinkedHashMap<>();
        if (!resting.levels().isEmpty()) {
            for (Holder<Enchantment> enchantment : EnchantmentOrder.inTooltips(registries)) {
                enchantment.unwrapKey().filter(resting::has).ifPresent(key -> levels.put(enchantment, resting.of(key)));
            }
        }
        return levels;
    }

    private static Arrangement<Holder<Enchantment>> arrangement(ItemStack stack, HolderLookup.Provider registries) {
        Map<Holder<Enchantment>, Integer> active = new LinkedHashMap<>();
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            active.put(entry.getKey(), entry.getIntValue());
        }
        return new Arrangement<>(active, resting(stack, registries));
    }

    private static void apply(ItemStack stack, Arrangement<Holder<Enchantment>> before, Arrangement<Holder<Enchantment>> after) {
        Map<ResourceKey<Enchantment>, Integer> resting = new HashMap<>(RestingEnchantments.on(stack).levels());
        before.resting().keySet().forEach(enchantment -> enchantment.unwrapKey().ifPresent(resting::remove));
        after.resting().forEach((enchantment, level) -> enchantment.unwrapKey().ifPresent(key -> resting.put(key, level)));
        // Resting ones first, because setting the active ones forgets the progress of whatever isn't on the item either way.
        RestingEnchantments.put(stack, resting);
        ItemEnchantments.Mutable active = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        after.active().forEach(active::set);
        EnchantmentHelper.setEnchantments(stack, active.toImmutable());
    }

    /** False, with nothing changed, if the setting is off or this enchantment isn't at rest on the item. */
    public static boolean activate(ItemStack stack, Holder<Enchantment> enchantment, HolderLookup.Provider registries) {
        if (!areOn()) {
            return false;
        }
        Arrangement<Holder<Enchantment>> before = arrangement(stack, registries);
        Optional<Arrangement<Holder<Enchantment>>> after = SwapRules.activate(before, enchantment, TRAITS);
        after.ifPresent(arrangement -> apply(stack, before, arrangement));
        return after.isPresent();
    }

    /**
     * Makes active whatever no longer has a reason to rest, after something else left the item. While swapping is off,
     * these are only Temper's own, which {@link #restSwitchedOff} may have put there.
     */
    public static void wake(ItemStack stack, HolderLookup.Provider registries) {
        if (stack.has(TemperComponents.RESTING_ENCHANTMENTS)) {
            Arrangement<Holder<Enchantment>> before = arrangement(stack, registries);
            if (!areOn()) {
                before.resting().keySet().removeIf(enchantment -> !CustomEnchantments.isCustom(enchantment));
            }
            apply(stack, before, SwapRules.wake(before, TRAITS));
        }
    }

    /**
     * One that is switched off stands in nobody's way, so something it excludes can join it on the item. It is put to rest
     * then, or both would work once it is switched on again. Which of the two came first can't be told any later than this.
     *
     * @param before what the item had until just now
     */
    public static void restSwitchedOff(ItemStack stack, ItemEnchantments before) {
        ItemEnchantments now = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (now.size() < 2 || now.equals(before)) {
            return;
        }
        for (Holder<Enchantment> idle : now.keySet()) {
            boolean isIdle = CustomEnchantments.isSwitchedOff(idle) && TRAITS.mayRest(idle);
            if (isIdle && now.keySet().stream().anyMatch(other -> !CustomEnchantments.isSwitchedOff(other) && excludeEachOther(idle, other)
                    && (before.getLevel(idle) == 0 || before.getLevel(other) == 0))) {
                // Straight into the component, so that its progress stays.
                ItemEnchantments.Mutable active = new ItemEnchantments.Mutable(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
                active.set(idle, 0);
                idle.unwrapKey().ifPresent(key -> rest(stack, key, now.getLevel(idle)));
                stack.set(DataComponents.ENCHANTMENTS, active.toImmutable());
            }
        }
    }

    public static void rest(ItemStack stack, ResourceKey<Enchantment> enchantment, int level) {
        Map<ResourceKey<Enchantment>, Integer> resting = new HashMap<>(RestingEnchantments.on(stack).levels());
        resting.merge(enchantment, level, Math::max);
        RestingEnchantments.put(stack, resting);
    }

    /** Something else, such as a command, may put on an enchantment that the item already has at rest. The higher level counts. */
    public static void mergeRepeated(ItemStack stack) {
        RestingEnchantments resting = stack.get(TemperComponents.RESTING_ENCHANTMENTS);
        if (resting == null) {
            return;
        }
        ItemEnchantments active = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        Map<ResourceKey<Enchantment>, Integer> left = new HashMap<>(resting.levels());
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(active);
        for (Holder<Enchantment> enchantment : active.keySet()) {
            Integer level = enchantment.unwrapKey().map(left::remove).orElse(null);
            if (level != null) {
                merged.upgrade(enchantment, level);
            }
        }
        if (left.size() < resting.levels().size()) {
            RestingEnchantments.put(stack, left);
            stack.set(DataComponents.ENCHANTMENTS, merged.toImmutable());
        }
    }

    /** Does the swap a player asked for on the held item or on one in the open menu, if it is theirs to change. */
    public static void request(ServerPlayer player, int containerId, int slotIndex, Holder<Enchantment> enchantment) {
        boolean swapped = !player.isSpectator() && player.isAlive()
                && (slotIndex == HELD ? swapHeld(player, enchantment) : swapInMenu(player, containerId, slotIndex, enchantment));
        if (swapped) {
            float pitch = 1.4F + player.getRandom().nextFloat() * 0.1F;
            player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.5F, pitch);
            TemperTriggers.SWAPPED.trigger(player, 1);
        } else {
            Temper.LOGGER.debug("{} asked for an enchantment swap that isn't possible", player.getPlainTextName());
        }
    }

    private static boolean swapHeld(ServerPlayer player, Holder<Enchantment> enchantment) {
        if (!activate(player.getMainHandItem(), enchantment, player.registryAccess())) {
            return false;
        }
        player.sendOverlayMessage(Component.translatable("temper.swap.done", EnchantmentNames.of(player.getMainHandItem(), enchantment)));
        return true;
    }

    private static boolean swapInMenu(ServerPlayer player, int containerId, int slotIndex, Holder<Enchantment> enchantment) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != containerId || slotIndex < 0 || slotIndex >= menu.slots.size() || !menu.stillValid(player)) {
            return false;
        }
        Slot slot = menu.getSlot(slotIndex);
        // Rules out result slots, whose item isn't the player's yet.
        if (slot.isFake() || !slot.hasItem() || !slot.allowModification(player)) {
            return false;
        }
        // What was counted for the item so far would stay with the one that is replaced.
        HistoryKeeper.write(player);
        ItemStack changed = slot.getItem().copy();
        if (!activate(changed, enchantment, player.registryAccess())) {
            return false;
        }
        slot.set(changed);
        menu.broadcastChanges();
        return true;
    }
}
