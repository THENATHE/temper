package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** Enchantments moving straight from one item to another at the enchanting table. */
public class TransferGameTests {
    private static void run(GameTestHelper helper, boolean swapping, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            bench.player.setExperienceLevels(50);
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, swapping, () -> test.accept(bench));
        }
        helper.succeed();
    }

    static TemperTableMenu table(Bench bench, ItemStack from, ItemStack to) {
        TemperTableMenu menu = WorkshopGameTests.openTable(bench, 20, true);
        menu.getSlot(0).set(from);
        menu.getSlot(1).set(to);
        return menu;
    }

    private static void choose(Bench bench, TemperTableMenu menu, ResourceKey<Enchantment> key) {
        menu.choose(bench.player, bench.enchantment(key));
    }

    @GameTest
    public void levelAndProgressMoveAndNothingElseDoes(GameTestHelper helper) {
        run(helper, false, bench -> {
            ItemStack from = CurseCleanserGameTests.storiedSword(bench);
            from.setDamageValue(from.getMaxDamage());
            ItemStack before = from.copy();
            ItemStack to = bench.item(Items.DIAMOND_SWORD, Enchantments.KNOCKBACK, 1);
            to.setDamageValue(55);
            TemperTableMenu menu = table(bench, from, to);
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.LOOTING), Status.READY, "Looting");
            choose(bench, menu, Enchantments.LOOTING);
            ItemStack left = menu.getSlot(0).getItem();
            ItemStack right = menu.getSlot(1).getItem();
            bench.equal(bench.level(right, Enchantments.LOOTING), 2, "Looting that arrived");
            bench.equal(Bench.points(right, Enchantments.LOOTING), 41, "progress that arrived");
            bench.equal(bench.level(right, Enchantments.KNOCKBACK), 1, "Knockback that was there");
            bench.equal(right.getDamageValue(), 55, "damage of the second sword");
            bench.isTrue(!right.has(TemperComponents.PINNACLE_HISTORY), "no upgrade history should come along");
            bench.equal(bench.level(left, Enchantments.LOOTING), 0, "Looting left behind");
            bench.equal(Bench.points(left, Enchantments.LOOTING), 0, "progress left behind");
            for (var component : List.of(TemperComponents.PINNACLE_HISTORY, TemperComponents.RESTING_ENCHANTMENTS,
                    DataComponents.DAMAGE, DataComponents.REPAIR_COST)) {
                bench.equal(left.get(component), before.get(component), component + " of the first sword");
            }
            bench.equal(bench.level(left, Enchantments.SHARPNESS), 6, "Sharpness of the first sword");
            int price = 2 * bench.enchantment(Enchantments.LOOTING).value().getAnvilCost();
            if (!FabricLoader.getInstance().isModLoaded("taxfreelevels")) {
                bench.equal(bench.player.experienceLevel, 50 - price, "levels left");
            }
            choose(bench, menu, Enchantments.LOOTING);
            bench.equal(bench.level(menu.getSlot(1).getItem(), Enchantments.LOOTING), 2, "Looting after asking again");
            menu.removed(bench.player);
            bench.equal(CurseCleanserGameTests.count(bench, Items.DIAMOND_SWORD), 2, "swords after closing");
        });
    }

    @GameTest
    public void whatMayNotMoveStays(GameTestHelper helper) {
        run(helper, false, bench -> {
            ItemStack from = CurseCleanserGameTests.cursed(bench, CurseCleanserGameTests.storiedSword(bench));
            ItemStack before = from.copy();
            TemperTableMenu menu = table(bench, from, new ItemStack(Items.IRON_SWORD));
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SHARPNESS), Status.RAISED, "Sharpness above its maximum");
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.VANISHING_CURSE), null, "a curse");
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SMITE), null, "Smite at rest while swapping is off");
            menu.getSlot(1).set(CurseCleanserGameTests.cursed(bench, new ItemStack(Items.IRON_SWORD)));
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.LOOTING), Status.CURSED_TARGET, "onto a cursed sword");
            menu.getSlot(1).set(bench.item(Items.IRON_SWORD, Enchantments.LOOTING, 1));
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.LOOTING), Status.APPLIED, "onto a sword that has it");
            menu.getSlot(1).set(new ItemStack(Items.IRON_PICKAXE));
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.LOOTING), null, "onto a pickaxe");
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.UNBREAKING), Status.READY, "Unbreaking onto a pickaxe");
            bench.player.setExperienceLevels(1);
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.UNBREAKING), Status.NEEDS_LEVELS, "Unbreaking without the levels");
            for (var key : List.of(Enchantments.SHARPNESS, Enchantments.LOOTING, Enchantments.UNBREAKING, Enchantments.VANISHING_CURSE)) {
                choose(bench, menu, key);
            }
            bench.isTrue(ItemStack.matches(menu.getSlot(0).getItem(), before), "the first sword should be as it was");
            bench.isTrue(ItemStack.matches(menu.getSlot(1).getItem(), new ItemStack(Items.IRON_PICKAXE)), "the pickaxe should be as it was");

            menu.getSlot(0).set(bench.item(Items.DIAMOND_SWORD, Enchantments.SMITE, 2));
            menu.getSlot(1).set(bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 1));
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SMITE), Status.CONFLICTING, "Smite onto Sharpness while swapping is off");
            Bench.with(Settings.TRANSFER_ENCHANTMENTS, false, () ->
                    bench.isTrue(!menu.getSlot(1).mayPlace(new ItemStack(Items.IRON_SWORD)), "the second slot should refuse a sword when turned off"));
        });
    }

    @GameTest
    public void setsThatExcludeEachOtherStaySets(GameTestHelper helper) {
        run(helper, true, bench -> {
            ItemStack from = CurseCleanserGameTests.storiedSword(bench);
            ItemStack to = bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 1);
            TemperTableMenu menu = table(bench, from, to);
            choose(bench, menu, Enchantments.BANE_OF_ARTHROPODS);
            ItemStack right = menu.getSlot(1).getItem();
            bench.equal(bench.resting(right, Enchantments.BANE_OF_ARTHROPODS), 3, "Bane at rest on the second sword");
            bench.equal(Bench.points(right, Enchantments.BANE_OF_ARTHROPODS), 7, "its progress");
            bench.equal(bench.level(right, Enchantments.SHARPNESS), 1, "Sharpness that was active");
            bench.equal(bench.resting(menu.getSlot(0).getItem(), Enchantments.BANE_OF_ARTHROPODS), 0, "Bane left behind");
            bench.equal(bench.resting(menu.getSlot(0).getItem(), Enchantments.SMITE), 6, "Smite that stayed");
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SMITE), Status.RAISED, "Smite above its maximum");

            ItemStack pair = bench.item(Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 2);
            EnchantmentSwaps.rest(pair, Enchantments.SILK_TOUCH, 1);
            menu.getSlot(0).set(pair);
            menu.getSlot(1).set(new ItemStack(Items.IRON_PICKAXE));
            choose(bench, menu, Enchantments.FORTUNE);
            bench.equal(bench.level(menu.getSlot(1).getItem(), Enchantments.FORTUNE), 2, "Fortune on the second pickaxe");
            bench.equal(bench.level(menu.getSlot(0).getItem(), Enchantments.SILK_TOUCH), 1, "Silk Touch, awake now");
        });
    }

    @GameTest
    public void progressKeepsItsShareOnOtherItems(GameTestHelper helper) {
        run(helper, false, bench -> {
            ItemStack from = bench.item(Items.NETHERITE_PICKAXE, Enchantments.EFFICIENCY, 2);
            int needed = ItemProgress.pointsNeeded(from, bench.enchantment(Enchantments.EFFICIENCY), 3);
            from.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.EFFICIENCY, needed / 2)));
            ItemStack to = new ItemStack(Items.GOLDEN_PICKAXE);
            int neededThere = ItemProgress.pointsNeeded(to, bench.enchantment(Enchantments.EFFICIENCY), 3);
            TemperTableMenu menu = table(bench, from, to);
            choose(bench, menu, Enchantments.EFFICIENCY);
            bench.equal(bench.level(menu.getSlot(1).getItem(), Enchantments.EFFICIENCY), 2, "Efficiency");
            int points = Bench.points(menu.getSlot(1).getItem(), Enchantments.EFFICIENCY);
            bench.isTrue(Math.abs(points - neededThere / 2) <= 1, "about half of " + neededThere + " should be there, not " + points);
        });
    }

    @GameTest
    public void unearnedLevelsStartOver(GameTestHelper helper) {
        run(helper, false, bench -> {
            TemperTableMenu menu = table(bench, bench.item(Items.HARNESS.white(), Enchantments.PROTECTION, 4), new ItemStack(Items.DIAMOND_CHESTPLATE));
            choose(bench, menu, Enchantments.PROTECTION);
            bench.equal(bench.level(menu.getSlot(1).getItem(), Enchantments.PROTECTION), 1, "Protection from a harness, which never earns it");
            menu = table(bench, bench.item(Items.DIAMOND_HORSE_ARMOR, Enchantments.PROTECTION, 3), new ItemStack(Items.DIAMOND_CHESTPLATE));
            choose(bench, menu, Enchantments.PROTECTION);
            bench.equal(bench.level(menu.getSlot(1).getItem(), Enchantments.PROTECTION), 3, "Protection from horse armour, which earns it");
        });
    }

    /** Before animal armour earned its levels, it got them all for nothing. */
    @GameTest
    public void freeMaximumsStartOverButEarnedOnesDoNot(GameTestHelper helper) {
        run(helper, false, bench -> {
            ItemStack old = bench.item(Items.DIAMOND_HORSE_ARMOR, Enchantments.PROTECTION, 4);
            TemperTableMenu menu = table(bench, old, new ItemStack(Items.DIAMOND_CHESTPLATE));
            choose(bench, menu, Enchantments.PROTECTION);
            bench.equal(bench.level(menu.getSlot(1).getItem(), Enchantments.PROTECTION), 1, "Protection from horse armour that always had IV");

            ItemStack used = bench.item(Items.DIAMOND_HORSE_ARMOR, Enchantments.PROTECTION, 3);
            ItemProgress.add(used, 100_000);
            bench.equal(bench.level(used, Enchantments.PROTECTION), 4, "Protection after much use");
            menu = table(bench, used, new ItemStack(Items.DIAMOND_CHESTPLATE));
            choose(bench, menu, Enchantments.PROTECTION);
            bench.equal(bench.level(menu.getSlot(1).getItem(), Enchantments.PROTECTION), 4, "Protection from horse armour that earned IV");
            bench.isTrue(ItemStack.matches(menu.getSlot(0).getItem(), new ItemStack(Items.DIAMOND_HORSE_ARMOR)), "nothing should stay behind on the armour");

            ItemStack harness = bench.item(Items.HARNESS.white(), CustomEnchantments.SWIFTNESS.key(), 3);
            menu = table(bench, harness, new ItemStack(Items.ELYTRA));
            choose(bench, menu, CustomEnchantments.SWIFTNESS.key());
            bench.equal(bench.level(menu.getSlot(1).getItem(), CustomEnchantments.SWIFTNESS.key()), 1, "Swiftness from a harness that always had III");
        });
    }

    @GameTest
    public void aShiftClickPutsTheSecondItemIn(GameTestHelper helper) {
        run(helper, false, bench -> {
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 20, true);
            bench.player.getInventory().setItem(9, bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 2));
            bench.player.getInventory().setItem(10, new ItemStack(Items.STONE_SWORD));
            bench.shiftClick(menu, 2);
            bench.shiftClick(menu, 3);
            bench.isTrue(menu.getSlot(0).getItem().is(Items.IRON_SWORD) && menu.getSlot(1).getItem().is(Items.STONE_SWORD), "both swords should be in");
        });
    }
}
