package com.thenathe.temper.table;

import com.thenathe.temper.EnchantmentOrder;
import com.thenathe.temper.TemperTags;
import com.thenathe.temper.WiderEnchantments;
import com.thenathe.temper.compat.AttachedElytra;
import com.thenathe.temper.curse.CurseBargain;
import com.thenathe.temper.curse.CursePurchase;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.swapping.RestingEnchantments;
import com.thenathe.temper.table.TableChoice.Status;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Works out what an enchanting table offers for the items lying in it. */
public final class TableChoices {
    private TableChoices() {
    }

    public static int levelCost(Enchantment enchantment) {
        return enchantment.getAnvilCost();
    }

    /** Dearer enchantments, going by vanilla's own scale, need more books around the table. */
    public static int booksNeeded(Enchantment enchantment) {
        return Math.max(0, 2 * enchantment.getMinCost(1) - 5);
    }

    public static boolean isBook(ItemStack stack) {
        return stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK);
    }

    /** A book beside the item means enchantments are being moved off it rather than bought. */
    public static boolean isMoving(ItemStack ingredient, TableSurroundings surroundings, Player player) {
        return isBook(ingredient) && canMove(surroundings, player);
    }

    public static boolean canMove(TableSurroundings surroundings, Player player) {
        return surroundings.canMove() || player.hasInfiniteMaterials();
    }

    public static List<TableChoice> list(Player player, ItemStack item, ItemStack ingredient, TableSurroundings surroundings) {
        return list(player, item, ingredient, surroundings, false);
    }

    /** @param cursed whether a curse comes with whatever is bought, which makes it cheaper */
    public static List<TableChoice> list(Player player, ItemStack item, ItemStack ingredient, TableSurroundings surroundings, boolean cursed) {
        if (item.isEmpty() || !EnchantmentHelper.canStoreEnchantments(item)) {
            return List.of();
        }
        if (isMoving(ingredient, surroundings, player)) {
            return movable(player, item, ingredient, surroundings);
        }
        if (EnchantmentTransfer.isTransferring(item, ingredient, surroundings, player)) {
            return EnchantmentTransfer.choices(player, item, ingredient, surroundings);
        }
        return isBook(ingredient) ? BookFeeding.choices(player, item, ingredient) : purchasable(player, item, ingredient, surroundings, cursed);
    }

    private static List<TableChoice> movable(Player player, ItemStack item, ItemStack book, TableSurroundings surroundings) {
        List<TableChoice> choices = new ArrayList<>();
        for (Holder<Enchantment> enchantment : EnchantmentOrder.inTooltips(player.registryAccess())) {
            // An enchantment that is switched off can't be put on anything, so moving it would only destroy it.
            if (levelOn(item, enchantment) == 0 || DisabledEnchantments.isDisabled(enchantment)) {
                continue;
            }
            // Curses only come off gear by being lifted, or a cheap bargain at the table would cost nothing in the end.
            if (enchantment.is(EnchantmentTags.CURSE) && !isBook(item)) {
                continue;
            }
            if (BookFeeding.feeds(item, book, enchantment)) {
                choices.add(BookFeeding.choice(enchantment));
                continue;
            }
            int books = booksNeeded(enchantment.value());
            List<Holder<Enchantment>> conflicts = conflicts(book, enchantment, player.registryAccess());
            Status status = Status.READY;
            if (levelOn(book, enchantment) > 0) {
                status = Status.APPLIED;
            } else if (!conflicts.isEmpty()) {
                status = Status.CONFLICTING;
            } else if (surroundings.books() < books && !player.hasInfiniteMaterials()) {
                status = Status.NEEDS_BOOKS;
            }
            choices.add(new TableChoice(enchantment, 0, books, status, conflicts));
        }
        return choices;
    }

    private static List<TableChoice> purchasable(Player player, ItemStack item, ItemStack payment, TableSurroundings surroundings,
            boolean cursed) {
        List<TableChoice> choices = new ArrayList<>();
        for (Holder<Enchantment> enchantment : EnchantmentOrder.inTooltips(player.registryAccess())) {
            boolean resting = enchantment.unwrapKey().filter(RestingEnchantments.on(item)::has).isPresent();
            boolean applied = resting || levelOn(item, enchantment) > 0 || isOnAttachedElytra(item, enchantment);
            if (!applied && (DisabledEnchantments.isDisabled(enchantment) || !isBook(item) && !WiderEnchantments.accepts(item, enchantment))) {
                continue;
            }
            boolean unlocked = enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE) || CursePurchase.sells(item, enchantment)
                    || enchantment.unwrapKey().filter(surroundings.shelved()::contains).isPresent();
            // Nobody is told about a curse they haven't found, unless the table sells it anyway.
            if (enchantment.is(EnchantmentTags.CURSE) && !unlocked && !applied) {
                continue;
            }
            if (cursed && !applied && enchantment.is(EnchantmentTags.CURSE)) {
                continue;
            }
            choices.add(price(player, item, payment, surroundings, enchantment, applied, resting, unlocked, cursed));
        }
        choices.sort(Comparator.comparingInt(TableChoices::group));
        return choices;
    }

    /** The elytra joined to a chestplate counts as well, so nobody pays for the same thing twice. */
    static boolean isOnAttachedElytra(ItemStack item, Holder<Enchantment> enchantment) {
        return CustomEnchantments.isCustom(enchantment)
                && enchantment.unwrapKey().filter(key -> AttachedElytra.level(item, key) > 0).isPresent();
    }

    private static TableChoice price(Player player, ItemStack item, ItemStack payment, TableSurroundings surroundings,
            Holder<Enchantment> enchantment, boolean applied, boolean resting, boolean unlocked, boolean cursed) {
        int levels = levelCost(enchantment.value());
        int books = booksNeeded(enchantment.value());
        if (CursePurchase.sells(item, enchantment)) {
            levels = CursePurchase.levels();
            books = 0;
        } else if (cursed) {
            levels = CurseBargain.price(levels);
            books = CurseBargain.price(books);
        }
        List<Holder<Enchantment>> conflicts = conflicts(item, enchantment, player.registryAccess());
        Status status = Status.READY;
        if (applied) {
            status = resting ? Status.RESTING : Status.APPLIED;
        } else if (!unlocked && !player.hasInfiniteMaterials()) {
            status = Status.LOCKED;
        } else if (!conflicts.isEmpty() && !canRest(item, enchantment, conflicts)) {
            status = Status.CONFLICTING;
        } else if (!player.hasInfiniteMaterials()) {
            if (surroundings.books() < books) {
                status = Status.NEEDS_BOOKS;
            } else if (player.experienceLevel < levels) {
                status = Status.NEEDS_LEVELS;
            } else if (!payment.is(TemperTags.TABLE_PAYMENT)) {
                status = Status.NEEDS_PAYMENT;
            }
        }
        return new TableChoice(enchantment, levels, books, status, conflicts);
    }

    /** What can be had first, then curses, then what is still locked. */
    private static int group(TableChoice choice) {
        if (choice.status() == Status.LOCKED) {
            return 2;
        }
        return choice.enchantment().is(EnchantmentTags.CURSE) ? 1 : 0;
    }

    public static Optional<TableChoice> find(List<TableChoice> choices, Holder<Enchantment> enchantment) {
        return choices.stream().filter(choice -> choice.enchantment().equals(enchantment)).findFirst();
    }

    /** Whether the enchantment can go on at rest, beside those that exclude it. A book never holds any at rest. */
    static boolean canRest(ItemStack item, Holder<Enchantment> enchantment, List<Holder<Enchantment>> conflicts) {
        return !isBook(item) && conflicts.stream().allMatch(other -> EnchantmentSwaps.canShareItem(enchantment, other));
    }

    private static int levelOn(ItemStack stack, Holder<Enchantment> enchantment) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment);
    }

    /** What the player switched off still has its place on the item, so it counts as well. */
    static List<Holder<Enchantment>> conflicts(ItemStack stack, Holder<Enchantment> enchantment, HolderLookup.Provider registries) {
        return Stream.concat(EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream(),
                        EnchantmentSwaps.switchedOff(stack, registries).keySet().stream())
                .filter(other -> !other.equals(enchantment) && !Enchantment.areCompatible(enchantment, other))
                .toList();
    }
}
