package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Settings;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

/** Gear cut back into material in a stonecutter. */
public class SalvageGameTests {
    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.STONECUTTER);
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    static StonecutterMenu stonecutter(Bench bench, ItemStack stack) {
        StonecutterMenu menu = bench.open(new StonecutterMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
        menu.getSlot(0).set(stack);
        return menu;
    }

    private static ItemStack worn(Item item, double share) {
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue((int) (stack.getMaxDamage() * share));
        return stack;
    }

    private static void gives(Bench bench, ItemStack stack, Item material, int count) {
        StonecutterMenu menu = stonecutter(bench, stack);
        menu.clickMenuButton(bench.player, 0);
        ItemStack shown = menu.getSlot(1).getItem();
        bench.isTrue(count == 0 ? shown.isEmpty() : shown.is(material) && shown.getCount() == count, stack + " worn " + stack.getDamageValue() + " gives " + shown);
    }

    @GameTest
    public void lessWornGearGivesMore(GameTestHelper helper) {
        run(helper, bench -> {
            gives(bench, worn(Items.DIAMOND_CHESTPLATE, 0), Items.DIAMOND, 4);
            gives(bench, worn(Items.DIAMOND_CHESTPLATE, 0.5), Items.DIAMOND, 2);
            gives(bench, worn(Items.DIAMOND_CHESTPLATE, 1), Items.DIAMOND, 0);
            gives(bench, worn(Items.IRON_SWORD, 0.8), Items.IRON_NUGGET, 2);
            gives(bench, worn(Items.LEATHER_BOOTS, 0), Items.LEATHER, 2);
            gives(bench, new ItemStack(Items.ELYTRA), Items.PHANTOM_MEMBRANE, 0);
            gives(bench, new ItemStack(Items.BOW), Items.STRING, 0);
            Bench.with(Settings.SALVAGE_PERCENT, 100, () -> gives(bench, worn(Items.DIAMOND_CHESTPLATE, 0), Items.DIAMOND, 8));
            Bench.with(Settings.SALVAGE, false, () -> gives(bench, worn(Items.DIAMOND_CHESTPLATE, 0), Items.DIAMOND, 0));
        });
    }

    @GameTest
    public void oneItemIsUsedOnce(GameTestHelper helper) {
        run(helper, bench -> {
            StonecutterMenu menu = stonecutter(bench, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 3));
            menu.clickMenuButton(bench.player, 0);
            ItemStack taken = bench.pickUp(menu, 1);
            bench.isTrue(taken.is(Items.DIAMOND) && taken.getCount() == 4, "taken: " + taken);
            bench.isTrue(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty(), "nothing should be left");

            bench.player.getInventory().setItem(9, new ItemStack(Items.DIAMOND_CHESTPLATE));
            menu = bench.open(new StonecutterMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
            bench.shiftClick(menu, 2);
            bench.isTrue(menu.getSlot(0).getItem().is(Items.DIAMOND_CHESTPLATE), "a shift-click should put it in");
            menu.clickMenuButton(bench.player, 0);
            bench.shiftClick(menu, 1);
            bench.equal(CurseCleanserGameTests.count(bench, Items.DIAMOND), 4, "diamonds after a shift-click");
            bench.isTrue(menu.getSlot(0).getItem().isEmpty(), "the chestplate should be used up");
        });
    }

    /** The game keeps the choice when the same kind of item takes the first one's place. */
    @GameTest
    public void aWornItemCantTakeTheChoiceOfANewOne(GameTestHelper helper) {
        run(helper, bench -> {
            StonecutterMenu menu = stonecutter(bench, new ItemStack(Items.DIAMOND_CHESTPLATE));
            menu.clickMenuButton(bench.player, 0);
            menu.getSlot(0).set(worn(Items.DIAMOND_CHESTPLATE, 0.9));
            bench.isTrue(menu.getSlot(1).getItem().isEmpty(), "the choice should be gone with the first chestplate");
            menu.clickMenuButton(bench.player, 0);
            bench.isTrue(menu.getSlot(1).getItem().isEmpty(), "nearly nothing is left of the second");
        });
    }

    @GameTest
    public void netheriteGivesDiamondsOrScrap(GameTestHelper helper) {
        run(helper, bench -> {
            StonecutterMenu menu = stonecutter(bench, new ItemStack(Items.NETHERITE_CHESTPLATE));
            bench.equal(menu.getVisibleRecipes().size(), 2, "choices");
            menu.clickMenuButton(bench.player, 1);
            bench.isTrue(menu.getSlot(1).getItem().is(Items.NETHERITE_SCRAP) && menu.getSlot(1).getItem().getCount() == 2, "scrap: " + menu.getSlot(1).getItem());
            menu.clickMenuButton(bench.player, 0);
            ItemStack taken = bench.pickUp(menu, 1);
            bench.isTrue(taken.is(Items.DIAMOND) && taken.getCount() == 4, "diamonds: " + taken);
            bench.isTrue(menu.getSlot(1).getItem().isEmpty(), "the scrap should be gone with the chestplate");
        });
    }

    @GameTest
    public void stoneIsStillCut(GameTestHelper helper) {
        run(helper, bench -> {
            StonecutterMenu menu = stonecutter(bench, new ItemStack(Items.STONE, 3));
            bench.isTrue(menu.getVisibleRecipes().size() > 3, "stone should have its choices");
            menu.clickMenuButton(bench.player, 0);
            bench.isTrue(!bench.pickUp(menu, 1).isEmpty(), "stone should give something");
            bench.equal(menu.getSlot(0).getItem().getCount(), 2, "stone left");
            bench.isTrue(!menu.getSlot(1).getItem().isEmpty(), "the choice should stay for the rest");
        });
    }
}
