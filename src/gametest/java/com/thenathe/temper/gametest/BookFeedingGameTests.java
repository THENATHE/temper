package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** Books of what an item already has, used up at the enchanting table. */
public class BookFeedingGameTests {
    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    private static void choose(Bench bench, TemperTableMenu menu, ResourceKey<Enchantment> key) {
        menu.choose(bench.player, bench.enchantment(key));
    }

    @GameTest
    public void aBookBringsItsEnchantmentOn(GameTestHelper helper) {
        run(helper, bench -> {
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 0, false);
            menu.getSlot(0).set(bench.item(Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 1, Enchantments.EFFICIENCY, 1));
            menu.getSlot(1).set(bench.item(Items.ENCHANTED_BOOK, Enchantments.FORTUNE, 1, Enchantments.EFFICIENCY, 1, Enchantments.SHARPNESS, 1));
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.FORTUNE), Status.FEEDS, "Fortune");
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SHARPNESS), null, "Sharpness, which the pickaxe lacks");

            choose(bench, menu, Enchantments.FORTUNE);
            ItemStack pickaxe = menu.getSlot(0).getItem();
            int needed = ItemProgress.pointsNeeded(pickaxe, bench.enchantment(Enchantments.FORTUNE), 2);
            bench.equal(Bench.points(pickaxe, Enchantments.FORTUNE), Math.ceilDiv(needed, 4), "Fortune after its book");
            bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), 0, "Efficiency after a book of Fortune");
            ItemStack rest = menu.getSlot(1).getItem();
            bench.equal(bench.level(rest, Enchantments.FORTUNE), 0, "Fortune left in the book");
            bench.equal(bench.level(rest, Enchantments.SHARPNESS), 1, "Sharpness left in the book");

            choose(bench, menu, Enchantments.EFFICIENCY);
            needed = ItemProgress.pointsNeeded(pickaxe, bench.enchantment(Enchantments.EFFICIENCY), 2);
            bench.equal(Bench.points(menu.getSlot(0).getItem(), Enchantments.EFFICIENCY), Math.ceilDiv(needed, 10), "Efficiency, which any table has");

            for (int i = 0; i < 3; i++) {
                menu.getSlot(1).set(bench.item(Items.ENCHANTED_BOOK, Enchantments.FORTUNE, 1));
                choose(bench, menu, Enchantments.FORTUNE);
                bench.isTrue(menu.getSlot(1).getItem().isEmpty(), "a book with nothing else is used up");
            }
            bench.equal(bench.level(menu.getSlot(0).getItem(), Enchantments.FORTUNE), 2, "Fortune after four books");
            bench.equal(bench.player.experienceLevel, 0, "levels it took");
        });
    }

    @GameTest
    public void aFinishedEnchantmentTakesNoBooks(GameTestHelper helper) {
        run(helper, bench -> {
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 0, false);
            ItemStack book = bench.item(Items.ENCHANTED_BOOK, Enchantments.FORTUNE, 1);
            menu.getSlot(0).set(bench.item(Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 3));
            menu.getSlot(1).set(book.copy());
            choose(bench, menu, Enchantments.FORTUNE);
            bench.isTrue(ItemStack.matches(menu.getSlot(1).getItem(), book), "the book should stay");

            menu.getSlot(0).set(bench.item(Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 1));
            Bench.with(Settings.FEED_BOOKS, false, () -> choose(bench, menu, Enchantments.FORTUNE));
            bench.isTrue(ItemStack.matches(menu.getSlot(1).getItem(), book), "the book should stay with the setting off");
        });
    }

    @GameTest
    public void besideAGrindstoneOtherRowsStillMove(GameTestHelper helper) {
        run(helper, bench -> {
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 0, true);
            menu.getSlot(0).set(bench.item(Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 1, Enchantments.EFFICIENCY, 2));
            menu.getSlot(1).set(bench.item(Items.ENCHANTED_BOOK, Enchantments.FORTUNE, 1));
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.FORTUNE), Status.FEEDS, "Fortune, which is in both");
            choose(bench, menu, Enchantments.EFFICIENCY);
            bench.equal(bench.level(menu.getSlot(0).getItem(), Enchantments.EFFICIENCY), 0, "Efficiency left on the pickaxe");
            bench.equal(bench.level(menu.getSlot(1).getItem(), Enchantments.EFFICIENCY), 1, "Efficiency in the book");
        });
    }
}
