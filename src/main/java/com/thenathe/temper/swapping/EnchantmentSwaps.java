package com.thenathe.temper.swapping;

import com.thenathe.temper.EnchantmentNames;
import com.thenathe.temper.EnchantmentOrder;
import com.thenathe.temper.Temper;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.advancement.TemperTriggers;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.history.HistoryKeeper;
import com.thenathe.temper.swapping.SwapRules.Arrangement;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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

/** Puts enchantments at rest on items, swaps them with active ones, and switches single ones off and on. */
public final class EnchantmentSwaps {
    /** Stands for the held item where a slot number is asked for. */
    public static final int HELD = -1;

    public enum State {
        ON,
        /** By the player's choice. */
        OFF,
        /** Because something else on the item excludes it. */
        RESTING
    }

    /**
     * One enchantment of an item, for the player to choose from.
     *
     * @param canChange whether it can be switched off, if it is on, or else made active
     */
    public record Entry(Holder<Enchantment> enchantment, int level, State state, boolean canChange) {
    }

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
        public boolean maySwitchOff(Holder<Enchantment> enchantment) {
            return mayRest(enchantment) && !enchantment.is(TemperTags.ALWAYS_ON);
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

    /** Whether players may switch single enchantments off, which doesn't need swapping to be on. */
    public static boolean canSwitchOff() {
        return TemperConfig.get(Settings.DISABLE_ENCHANTMENTS);
    }

    /** Whether only one of them can be active. Unlike the game's question, this doesn't change when one is switched off. */
    public static boolean excludeEachOther(Holder<Enchantment> first, Holder<Enchantment> second) {
        return !first.equals(second) && !WiderEnchantments.isMendingWithInfinity(first, second)
                && (first.value().exclusiveSet().contains(second) || second.value().exclusiveSet().contains(first));
    }

    /** Whether an item can have both although they exclude each other, with one of them at rest. */
    public static boolean canShareItem(Holder<Enchantment> first, Holder<Enchantment> second) {
        return areOn() && TRAITS.mayRest(first) && TRAITS.mayRest(second);
    }

    /** Enchantments at rest or switched off that the player can make active, in the order tooltips list them. */
    public static List<Holder<Enchantment>> choices(ItemStack stack, HolderLookup.Provider registries) {
        if (!stack.has(TemperComponents.RESTING_ENCHANTMENTS)) {
            return List.of();
        }
        return entries(stack, registries).stream().filter(entry -> entry.state() != State.ON && entry.canChange()).map(Entry::enchantment).toList();
    }

    /** Everything on the item, in the order tooltips list it. */
    public static List<Entry> entries(ItemStack stack, HolderLookup.Provider registries) {
        Arrangement<Holder<Enchantment>> now = arrangement(stack, registries);
        List<Entry> entries = new ArrayList<>();
        for (Holder<Enchantment> enchantment : EnchantmentOrder.inTooltips(registries)) {
            if (now.resting().containsKey(enchantment)) {
                entries.add(new Entry(enchantment, now.resting().get(enchantment), State.RESTING, canActivate(now, enchantment)));
            } else if (now.off().contains(enchantment)) {
                entries.add(new Entry(enchantment, now.active().get(enchantment), State.OFF, canActivate(now, enchantment)));
            } else if (now.active().containsKey(enchantment)) {
                boolean canChange = canSwitchOff() && SwapRules.switchOff(now, enchantment, TRAITS).isPresent();
                entries.add(new Entry(enchantment, now.active().get(enchantment), State.ON, canChange));
            }
        }
        return entries;
    }

    /** The same entries with those that exclude each other side by side. */
    public static List<Entry> rivalsTogether(List<Entry> entries) {
        List<Holder<Enchantment>> order = SwapRules.rivalsTogether(entries.stream().map(Entry::enchantment).toList(), TRAITS);
        return entries.stream().sorted(Comparator.comparingInt(entry -> order.indexOf(entry.enchantment()))).toList();
    }

    /** What is switched off can come back while either setting is on, so that turning off one of them strands nothing. */
    private static boolean canActivate(Arrangement<Holder<Enchantment>> now, Holder<Enchantment> enchantment) {
        boolean allowed = areOn() || canSwitchOff() && now.off().contains(enchantment);
        return allowed && SwapRules.activate(now, enchantment, TRAITS).isPresent();
    }

    /** What the player switched off, with its levels. It still has its place on the item. */
    public static Map<Holder<Enchantment>, Integer> switchedOff(ItemStack stack, HolderLookup.Provider registries) {
        Map<Holder<Enchantment>, Integer> levels = new LinkedHashMap<>();
        if (!RestingEnchantments.on(stack).switchedOff().isEmpty()) {
            Arrangement<Holder<Enchantment>> now = arrangement(stack, registries);
            now.off().forEach(enchantment -> levels.put(enchantment, now.active().get(enchantment)));
        }
        return levels;
    }

    /** What would be put to rest if this one were made active. */
    public static List<Holder<Enchantment>> excludedBy(ItemStack stack, Holder<Enchantment> enchantment, HolderLookup.Provider registries) {
        return SwapRules.excludedBy(enchantment, arrangement(stack, registries).active(), TRAITS);
    }

    /** Everything at rest or switched off, with its level. Any that this world doesn't know are left out. */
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
        Map<Holder<Enchantment>, Integer> resting = resting(stack, registries);
        Set<Holder<Enchantment>> off = new LinkedHashSet<>();
        RestingEnchantments stored = RestingEnchantments.on(stack);
        for (Holder<Enchantment> enchantment : List.copyOf(resting.keySet())) {
            boolean switchedOff = enchantment.unwrapKey().filter(stored::isSwitchedOff).isPresent();
            // Something that excludes it can have come onto the item since. Then it rests like any other.
            if (switchedOff && SwapRules.excludedBy(enchantment, active, TRAITS).isEmpty()) {
                active.put(enchantment, resting.remove(enchantment));
                off.add(enchantment);
            }
        }
        return new Arrangement<>(active, resting, off);
    }

    private static void apply(ItemStack stack, Arrangement<Holder<Enchantment>> before, Arrangement<Holder<Enchantment>> after) {
        Map<ResourceKey<Enchantment>, Integer> resting = new HashMap<>(RestingEnchantments.on(stack).levels());
        Set<ResourceKey<Enchantment>> off = new HashSet<>();
        before.resting().keySet().forEach(enchantment -> enchantment.unwrapKey().ifPresent(resting::remove));
        before.off().forEach(enchantment -> enchantment.unwrapKey().ifPresent(resting::remove));
        // Those left are unknown to this world, or can't wake while swapping is off.
        RestingEnchantments.on(stack).switchedOff().stream().filter(resting::containsKey).forEach(off::add);
        after.resting().forEach((enchantment, level) -> enchantment.unwrapKey().ifPresent(key -> resting.put(key, level)));
        ItemEnchantments.Mutable active = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        after.active().forEach((enchantment, level) -> {
            if (after.off().contains(enchantment)) {
                enchantment.unwrapKey().ifPresent(key -> {
                    resting.put(key, level);
                    off.add(key);
                });
            } else {
                active.set(enchantment, level);
            }
        });
        // Resting ones first, because setting the active ones forgets the progress of whatever isn't on the item either way.
        RestingEnchantments.put(stack, resting, off);
        EnchantmentHelper.setEnchantments(stack, active.toImmutable());
    }

    /** False, with nothing changed, if the settings don't allow it or this enchantment is neither at rest nor switched off. */
    public static boolean activate(ItemStack stack, Holder<Enchantment> enchantment, HolderLookup.Provider registries) {
        Arrangement<Holder<Enchantment>> before = arrangement(stack, registries);
        if (!canActivate(before, enchantment)) {
            return false;
        }
        SwapRules.activate(before, enchantment, TRAITS).ifPresent(after -> apply(stack, before, after));
        return true;
    }

    /** False, with nothing changed, if the setting is off, or this enchantment isn't on, is a curse or is always on. */
    public static boolean switchOff(ItemStack stack, Holder<Enchantment> enchantment, HolderLookup.Provider registries) {
        if (!canSwitchOff()) {
            return false;
        }
        Arrangement<Holder<Enchantment>> before = arrangement(stack, registries);
        Optional<Arrangement<Holder<Enchantment>>> after = SwapRules.switchOff(before, enchantment, TRAITS);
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

    /**
     * Something else, such as a command, may put on an enchantment that the item already has at rest. The higher level
     * counts, and what the player switched off stays off.
     */
    public static void mergeRepeated(ItemStack stack) {
        RestingEnchantments resting = stack.get(TemperComponents.RESTING_ENCHANTMENTS);
        if (resting == null) {
            return;
        }
        ItemEnchantments active = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        Map<ResourceKey<Enchantment>, Integer> left = new HashMap<>(resting.levels());
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(active);
        for (Holder<Enchantment> enchantment : active.keySet()) {
            ResourceKey<Enchantment> key = enchantment.unwrapKey().filter(resting::has).orElse(null);
            if (key == null) {
                continue;
            }
            if (resting.isSwitchedOff(key)) {
                left.merge(key, active.getLevel(enchantment), Math::max);
                merged.set(enchantment, 0);
            } else {
                merged.upgrade(enchantment, left.remove(key));
            }
        }
        ItemEnchantments result = merged.toImmutable();
        if (left.size() < resting.levels().size() || !result.equals(active)) {
            RestingEnchantments.put(stack, left);
            stack.set(DataComponents.ENCHANTMENTS, result);
        }
    }

    /** What a player can ask for. */
    private enum Change {
        ACTIVATE("temper.swap.done"),
        SWITCH_OFF("temper.swap.switched_off");

        private final String message;

        Change(String message) {
            this.message = message;
        }

        private boolean apply(ItemStack stack, Holder<Enchantment> enchantment, HolderLookup.Provider registries) {
            return this == ACTIVATE ? activate(stack, enchantment, registries) : switchOff(stack, enchantment, registries);
        }
    }

    /** Makes active what a player chose on the held item or on one in the open menu, if it is theirs to change. */
    public static void request(ServerPlayer player, int containerId, int slotIndex, Holder<Enchantment> enchantment) {
        request(player, containerId, slotIndex, enchantment, Change.ACTIVATE);
    }

    /** The same for switching an enchantment off. */
    public static void requestOff(ServerPlayer player, int containerId, int slotIndex, Holder<Enchantment> enchantment) {
        request(player, containerId, slotIndex, enchantment, Change.SWITCH_OFF);
    }

    private static void request(ServerPlayer player, int containerId, int slotIndex, Holder<Enchantment> enchantment, Change change) {
        boolean changed = !player.isSpectator() && player.isAlive()
                && (slotIndex == HELD ? changeHeld(player, enchantment, change) : changeInMenu(player, containerId, slotIndex, enchantment, change));
        if (changed) {
            float pitch = 1.4F + player.getRandom().nextFloat() * 0.1F;
            player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.5F, pitch);
            if (change == Change.ACTIVATE && areOn()) {
                TemperTriggers.SWAPPED.trigger(player, 1);
            }
        } else {
            Temper.LOGGER.debug("{} asked for a change of enchantments that isn't possible", player.getPlainTextName());
        }
    }

    private static boolean changeHeld(ServerPlayer player, Holder<Enchantment> enchantment, Change change) {
        if (!change.apply(player.getMainHandItem(), enchantment, player.registryAccess())) {
            return false;
        }
        player.sendOverlayMessage(Component.translatable(change.message, EnchantmentNames.of(player.getMainHandItem(), enchantment)));
        return true;
    }

    private static boolean changeInMenu(ServerPlayer player, int containerId, int slotIndex, Holder<Enchantment> enchantment, Change change) {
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
        if (!change.apply(changed, enchantment, player.registryAccess())) {
            return false;
        }
        slot.set(changed);
        menu.broadcastChanges();
        return true;
    }
}
