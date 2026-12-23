package com.thenathe.temper.table;

import com.thenathe.temper.EnchantmentOrder;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.DisabledEnchantments;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.leveling.ProgressEvents;
import com.thenathe.temper.table.TableChoice.Status;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** A book of something the item already has goes into the item and brings that enchantment on. */
public final class BookFeeding {
    private BookFeeding() {
    }

    public static boolean isOn() {
        return TemperConfig.get(Settings.FEED_BOOKS);
    }

    /** Whether the book has something for the item, or could once there is an item. */
    static boolean isFood(ItemStack item, ItemStack book) {
        return isOn() && book.is(Items.ENCHANTED_BOOK) && (item.isEmpty()
                || EnchantmentHelper.getEnchantmentsForCrafting(book).keySet().stream().anyMatch(enchantment -> feeds(item, book, enchantment)));
    }

    /** Only what is active and has levels left to earn from use. A resting enchantment has to be swapped in first. */
    static boolean feeds(ItemStack item, ItemStack book, Holder<Enchantment> enchantment) {
        int level = EnchantmentHelper.getEnchantmentsForCrafting(item).getLevel(enchantment);
        return isOn() && !TableChoices.isBook(item) && book.is(Items.ENCHANTED_BOOK)
                && level > 0 && level < enchantment.value().getMaxLevel()
                && EnchantmentHelper.getEnchantmentsForCrafting(book).getLevel(enchantment) > 0
                && ItemProgress.levelsThroughUse(item, enchantment) && !DisabledEnchantments.isDisabled(enchantment) && !BrokenItems.isBroken(item);
    }

    static List<TableChoice> choices(Player player, ItemStack item, ItemStack book) {
        return EnchantmentOrder.inTooltips(player.registryAccess()).stream()
                .filter(enchantment -> feeds(item, book, enchantment))
                .map(BookFeeding::choice)
                .toList();
    }

    static TableChoice choice(Holder<Enchantment> enchantment) {
        return new TableChoice(enchantment, 0, 0, Status.FEEDS, List.of());
    }

    /** How far a book brings the enchantment, in percent of its next level. One that any table sells is worth less. */
    public static int percent(Holder<Enchantment> enchantment) {
        return TemperConfig.get(enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE) ? Settings.FEED_BOOKS_COMMON_PERCENT : Settings.FEED_BOOKS_PERCENT);
    }

    /** Moves the enchantment from the book into the item's progress, and gives back what is left of the book. */
    static ItemStack feed(ServerPlayer player, ItemStack item, ItemStack book, Holder<Enchantment> enchantment) {
        int level = EnchantmentHelper.getEnchantmentsForCrafting(item).getLevel(enchantment);
        long needed = ItemProgress.pointsNeeded(item, enchantment, level + 1);
        int points = (int) Math.ceilDiv(needed * percent(enchantment), 100L);
        ProgressEvents.earn(item, other -> other.equals(enchantment) ? points : 0, player);
        EnchantmentHelper.updateEnchantments(book, enchantments -> enchantments.set(enchantment, 0));
        return EnchantmentHelper.getEnchantmentsForCrafting(book).isEmpty() ? ItemStack.EMPTY : book;
    }
}
