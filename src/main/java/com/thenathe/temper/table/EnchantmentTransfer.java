package com.thenathe.temper.table;

import com.thenathe.temper.EnchantmentOrder;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.leveling.EarnedMaximums;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.loot.LootEnchantments;
import com.thenathe.temper.station.CurseCleanser;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.swapping.RestingEnchantments;
import com.thenathe.temper.table.TableChoice.Status;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Moves an enchantment from the item in an enchanting table straight onto another one, with its level and progress. It
 * leaves the first item as it arrives on the second, and nothing else about either of them changes.
 */
public final class EnchantmentTransfer {
    private EnchantmentTransfer() {
    }

    static boolean isTransferring(ItemStack from, ItemStack to, TableSurroundings surroundings, Player player) {
        return canGive(from) && canReceive(to) && TableChoices.canMove(surroundings, player);
    }

    /** Books are left to the anvil and to moving enchantments onto them. */
    static boolean canReceive(ItemStack stack) {
        return TemperConfig.get(Settings.TRANSFER_ENCHANTMENTS) && stack.isDamageableItem() && stack.getCount() == 1 && !TableChoices.isBook(stack);
    }

    static boolean canGive(ItemStack stack) {
        return !TableChoices.isBook(stack)
                && (!EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty() || stack.has(TemperComponents.RESTING_ENCHANTMENTS));
    }

    /** What is at rest can move too, as long as swapping is on, and what is switched off always. */
    private static int levelOn(ItemStack stack, Holder<Enchantment> enchantment) {
        int active = EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment);
        boolean switchedOff = enchantment.unwrapKey().filter(RestingEnchantments.on(stack)::isSwitchedOff).isPresent();
        return active > 0 || !EnchantmentSwaps.areOn() && !switchedOff ? active : restingLevel(stack, enchantment);
    }

    private static int restingLevel(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(RestingEnchantments.on(stack)::of).orElse(0);
    }

    static List<TableChoice> choices(Player player, ItemStack from, ItemStack to, TableSurroundings surroundings) {
        List<TableChoice> choices = new ArrayList<>();
        boolean cursed = CurseCleanser.isCursed(to, player.registryAccess());
        for (Holder<Enchantment> enchantment : EnchantmentOrder.inTooltips(player.registryAccess())) {
            // Curses only come off in the curse cleanser.
            if (levelOn(from, enchantment) > 0 && !enchantment.is(EnchantmentTags.CURSE) && !DisabledEnchantments.isDisabled(enchantment)
                    && WiderEnchantments.accepts(to, enchantment)) {
                choices.add(judge(player, from, to, enchantment, cursed, surroundings));
            }
        }
        return choices;
    }

    private static TableChoice judge(Player player, ItemStack from, ItemStack to, Holder<Enchantment> enchantment, boolean cursed,
            TableSurroundings surroundings) {
        int books = TableChoices.booksNeeded(enchantment.value());
        int levels = price(enchantment.value().getAnvilCost(), arrivingLevel(from, to, enchantment), TemperConfig.get(Settings.TRANSFER_PRICE_PERCENT));
        List<Holder<Enchantment>> conflicts = TableChoices.conflicts(to, enchantment, player.registryAccess());
        Status status = Status.READY;
        if (EnchantmentHelper.getEnchantmentsForCrafting(to).getLevel(enchantment) > 0 || TableChoices.isOnAttachedElytra(to, enchantment)) {
            status = Status.APPLIED;
        } else if (restingLevel(to, enchantment) > 0) {
            status = Status.RESTING;
        } else if (levelOn(from, enchantment) > enchantment.value().getMaxLevel()) {
            status = Status.RAISED;
        } else if (cursed) {
            status = Status.CURSED_TARGET;
        } else if (!conflicts.isEmpty() && !TableChoices.canRest(to, enchantment, conflicts)) {
            status = Status.CONFLICTING;
        } else if (!player.hasInfiniteMaterials()) {
            if (surroundings.books() < books) {
                status = Status.NEEDS_BOOKS;
            } else if (player.experienceLevel < levels) {
                status = Status.NEEDS_LEVELS;
            }
        }
        return new TableChoice(enchantment, levels, books, status, conflicts);
    }

    static int price(int costPerLevel, int level, int percent) {
        return (int) Math.min(Integer.MAX_VALUE, Math.ceilDiv((long) costPerLevel * level * percent, 100));
    }

    /** What some items get for nothing, because they can't earn it, isn't worth more than the first level elsewhere. */
    private static int arrivingLevel(ItemStack from, ItemStack to, Holder<Enchantment> enchantment) {
        int level = levelOn(from, enchantment);
        boolean earned = ItemProgress.holdsProgress(from, enchantment) || enchantment.is(TemperTags.KEEPS_VANILLA_LEVELS);
        boolean proven = level < enchantment.value().getMaxLevel() || enchantment.unwrapKey().filter(key -> EarnedMaximums.isProven(from, key)).isPresent();
        return LootEnchantments.levelWhenApplied(to, enchantment, earned && proven ? level : 1);
    }

    /** @param atRest whether something on the second item excludes it */
    static void move(ItemStack from, ItemStack to, Holder<Enchantment> enchantment, boolean atRest, HolderLookup.Provider registries) {
        ResourceKey<Enchantment> key = enchantment.unwrapKey().orElseThrow();
        int level = arrivingLevel(from, to, enchantment);
        int points = arrivingPoints(from, to, enchantment, key, level);
        take(from, enchantment, key, registries);
        if (atRest) {
            EnchantmentSwaps.rest(to, key, level);
        } else {
            EnchantmentHelper.updateEnchantments(to, enchantments -> enchantments.set(enchantment, level));
        }
        ItemProgress.put(to, key, points);
    }

    private static int arrivingPoints(ItemStack from, ItemStack to, Holder<Enchantment> enchantment, ResourceKey<Enchantment> key, int level) {
        if (level != levelOn(from, enchantment) || level >= enchantment.value().getMaxLevel() || !ItemProgress.holdsProgress(to, enchantment)) {
            return 0;
        }
        return sameShare(ItemProgress.get(from).of(key), ItemProgress.pointsNeeded(from, enchantment, level + 1),
                ItemProgress.pointsNeeded(to, enchantment, level + 1));
    }

    /**
     * Levels take more points on durable items, so progress keeps its share of the way rather than its number. Otherwise
     * what a netherite tool has earned would be worth several levels on a golden one.
     */
    static int sameShare(int points, int neededBefore, int neededAfter) {
        long share = (long) points * neededAfter / Math.max(1, neededBefore);
        return (int) Math.clamp(share, 0, Math.max(0, neededAfter - 1));
    }

    private static void take(ItemStack from, Holder<Enchantment> enchantment, ResourceKey<Enchantment> key, HolderLookup.Provider registries) {
        EarnedMaximums.forget(from, key);
        if (RestingEnchantments.on(from).has(key)) {
            Map<ResourceKey<Enchantment>, Integer> resting = new HashMap<>(RestingEnchantments.on(from).levels());
            resting.remove(key);
            RestingEnchantments.put(from, resting);
            ItemProgress.forget(from, key);
        } else {
            EnchantmentHelper.updateEnchantments(from, enchantments -> enchantments.set(enchantment, 0));
        }
        EnchantmentSwaps.wake(from, registries);
    }
}
