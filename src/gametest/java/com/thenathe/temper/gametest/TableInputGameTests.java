package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

/** What lies in an enchanting table's second slot, and whether a grindstone is near, decides which one thing it does. */
public class TableInputGameTests {
    /** What the table made of its input, told by what Fire Aspect and Sharpness look like for a sword that has Sharpness II. */
    private record Reading(Status sharpness, Status fireAspect, boolean bargains) {
    }

    private static final Reading NOTHING = new Reading(null, null, false);
    private static final Reading SELLS_NOTHING_YET = new Reading(Status.APPLIED, Status.LOCKED, true);

    private static void expect(Bench bench, boolean grindstone, Supplier<ItemStack> second, Reading expected, String what) {
        TemperTableMenu menu = WorkshopGameTests.openTable(bench, 20, grindstone);
        menu.getSlot(TemperTableMenu.ITEM_SLOT).set(bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 2));
        menu.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(second.get());
        Reading reading = new Reading(WorkshopGameTests.status(bench, menu, Enchantments.SHARPNESS),
                WorkshopGameTests.status(bench, menu, Enchantments.FIRE_ASPECT), !menu.possibleCurses().isEmpty());
        bench.equal(reading, expected, what + (grindstone ? " with a grindstone" : " without a grindstone"));
    }

    @GameTest
    public void eachInputMeansOneThing(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.player.setExperienceLevels(100);
            Bench.with(values -> values.with(Settings.TRANSFER_ENCHANTMENTS, true).with(Settings.CURSED_BARGAINS, true), () -> {
                for (boolean grindstone : new boolean[] {false, true}) {
                    expect(bench, grindstone, () -> ItemStack.EMPTY, SELLS_NOTHING_YET, "an empty slot");
                    expect(bench, grindstone, () -> new ItemStack(Items.LAPIS_LAZULI, 3), SELLS_NOTHING_YET, "lapis");
                    Reading same = new Reading(Status.FEEDS, null, false);
                    expect(bench, grindstone, () -> bench.item(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 1), same, "a book of the same");
                }
                Reading moves = new Reading(Status.READY, null, false);
                expect(bench, true, () -> new ItemStack(Items.BOOK), moves, "an empty book");
                expect(bench, false, () -> new ItemStack(Items.BOOK), NOTHING, "an empty book");
                expect(bench, true, () -> bench.item(Items.ENCHANTED_BOOK, Enchantments.LOOTING, 1), moves, "a book of another kind");
                expect(bench, false, () -> bench.item(Items.ENCHANTED_BOOK, Enchantments.LOOTING, 1), NOTHING, "a book of another kind");
                expect(bench, true, () -> new ItemStack(Items.IRON_SWORD), moves, "a second sword");
                expect(bench, false, () -> new ItemStack(Items.IRON_SWORD), SELLS_NOTHING_YET, "a second sword");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void aBargainEndsWhenTheTableDoesSomethingElse(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            bench.player.setExperienceLevels(100);
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 20, true);
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 2));
            menu.clickMenuButton(bench.player, TemperTableMenu.BARGAIN_BUTTON);
            bench.isTrue(menu.isBargaining(), "the table should bargain");
            for (ItemStack second : new ItemStack[] {new ItemStack(Items.BOOK), new ItemStack(Items.IRON_SWORD)}) {
                menu.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(second);
                bench.isTrue(!menu.isBargaining(), "no bargain beside " + second);
            }
            menu.choose(bench.player, bench.enchantment(Enchantments.SHARPNESS), true);
            bench.equal(bench.level(menu.getSlot(1).getItem(), Enchantments.SHARPNESS), 0, "Sharpness moved by a click that meant a bargain");
        }
        helper.succeed();
    }

    @GameTest
    public void cursesStayOnTheGear(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            var brittle = CustomEnchantments.BRITTLE.key();
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 20, true);
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 2, brittle, 1));
            menu.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(new ItemStack(Items.BOOK));
            bench.equal(WorkshopGameTests.status(bench, menu, brittle), null, "Brittle beside a book");
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SHARPNESS), Status.READY, "Sharpness beside a book");
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(bench.item(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 1, brittle, 1));
            bench.equal(WorkshopGameTests.status(bench, menu, brittle), Status.READY, "Brittle from one book onto another");
        }
        helper.succeed();
    }
}
