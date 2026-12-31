package com.thenathe.temper.gametest;

import com.thenathe.temper.config.Settings;
import com.thenathe.temper.repair.RepairOverride;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Netherite scrap clearing the repair cost of an item, in a grindstone and in an anvil. */
public class ScrapResetGameTests {
    private static final BlockPos WORKPLACE = new BlockPos(2, 1, 3);

    private static void run(GameTestHelper helper, Block workplace, Consumer<Bench> test) {
        helper.setBlock(WORKPLACE, workplace);
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    static ItemStack scrap(int count) {
        return new ItemStack(Items.NETHERITE_SCRAP, count);
    }

    private static ItemStack worked(ItemStack stack, int repairCost) {
        stack.set(DataComponents.REPAIR_COST, repairCost);
        return stack;
    }

    /** What a sword should be after its cost is cleared: the same in everything else. */
    private static ItemStack cleared(ItemStack stack) {
        return worked(stack.copy(), 0);
    }

    @GameTest
    public void aGrindstoneClearsTheCostForFree(GameTestHelper helper) {
        run(helper, Blocks.GRINDSTONE, bench -> Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> {
            bench.player.setExperienceLevels(5);
            ItemStack sword = CurseCleanserGameTests.cursed(bench, CurseCleanserGameTests.storiedSword(bench));
            for (boolean scrapOnTop : List.of(false, true)) {
                GrindstoneMenu menu = scrapOnTop ? CurseCleanserGameTests.grindstone(bench, scrap(3), sword.copy())
                        : CurseCleanserGameTests.grindstone(bench, sword.copy(), scrap(3));
                String order = scrapOnTop ? ", scrap on top" : ", scrap below";
                ItemStack taken = bench.pickUp(menu, 2);
                bench.isTrue(ItemStack.matches(taken, cleared(sword)), "sword taken" + order + ": " + taken.getComponentsPatch());
                bench.equal(menu.getSlot(scrapOnTop ? 0 : 1).getItem().getCount(), 2, "scrap left" + order);
                bench.isTrue(menu.getSlot(scrapOnTop ? 1 : 0).getItem().isEmpty(), "the worked sword should be used up" + order);

                menu = scrapOnTop ? CurseCleanserGameTests.grindstone(bench, scrap(3), sword.copy())
                        : CurseCleanserGameTests.grindstone(bench, sword.copy(), scrap(3));
                bench.shiftClick(menu, 2);
                bench.isTrue(ItemStack.matches(bench.carried(Items.DIAMOND_SWORD), cleared(sword)), "sword after a shift-click" + order);
                bench.equal(CurseCleanserGameTests.count(bench, Items.DIAMOND_SWORD), 1, "swords after a shift-click" + order);
                bench.equal(menu.getSlot(scrapOnTop ? 0 : 1).getItem().getCount(), 2, "scrap left after a shift-click" + order);
            }
            bench.equal(bench.player.experienceLevel, 5, "levels");
            CurseCleanserGameTests.noExperience(bench);
        }));
    }

    @GameTest
    public void everyWayOfTakingItUsesOneScrap(GameTestHelper helper) {
        run(helper, Blocks.GRINDSTONE, bench -> {
            ItemStack sword = worked(new ItemStack(Items.IRON_SWORD), 3);
            for (int way = 0; way < 3; way++) {
                GrindstoneMenu menu = CurseCleanserGameTests.grindstone(bench, sword.copy(), scrap(2));
                ItemStack taken = WorkshopGameTests.takeAnotherWay(bench, menu, 2, way);
                bench.isTrue(ItemStack.matches(taken, cleared(sword)), "sword from a grindstone, way " + way);
                bench.equal(menu.getSlot(1).getItem().getCount(), 1, "scrap left in the grindstone, way " + way);
                bench.isTrue(menu.getSlot(0).getItem().isEmpty(), "the grindstone should be done with the sword, way " + way);
            }
            helper.setBlock(WORKPLACE, Blocks.ANVIL);
            bench.player.setExperienceLevels(3);
            for (int way = 0; way < 3; way++) {
                AnvilMenu menu = WorkshopGameTests.anvil(bench, sword.copy(), scrap(2));
                ItemStack taken = WorkshopGameTests.takeAnotherWay(bench, menu, 2, way);
                bench.isTrue(ItemStack.matches(taken, cleared(sword)), "sword from an anvil, way " + way);
                bench.equal(menu.getSlot(1).getItem().getCount(), 1, "scrap left in the anvil, way " + way);
                bench.isTrue(menu.getSlot(0).getItem().isEmpty(), "the anvil should be done with the sword, way " + way);
            }
            bench.equal(bench.player.experienceLevel, 0, "levels after three times in an anvil");
        });
    }

    @GameTest
    public void anAnvilTakesItsPriceOnce(GameTestHelper helper) {
        run(helper, Blocks.ANVIL, bench -> Bench.with(values -> values.with(Settings.SWAPPABLE_ENCHANTMENTS, true).with(Settings.ANVILS_REFUSE_BOOKS, true), () -> {
            ItemStack sword = CurseCleanserGameTests.cursed(bench, CurseCleanserGameTests.storiedSword(bench));
            AnvilMenu menu = WorkshopGameTests.anvil(bench, sword.copy(), scrap(3));
            bench.equal(menu.getCost(), 1, "price by default");
            bench.isTrue(bench.pickUp(menu, 2).isEmpty(), "nobody without a level should get it");
            bench.player.setExperienceLevels(1);
            ItemStack taken = bench.pickUp(menu, 2);
            bench.isTrue(ItemStack.matches(taken, cleared(sword)), "sword taken: " + taken.getComponentsPatch());
            bench.equal(bench.player.experienceLevel, 0, "levels left");
            bench.equal(menu.getSlot(1).getItem().getCount(), 2, "scrap left");

            menu = WorkshopGameTests.anvil(bench, scrap(3), sword.copy());
            bench.isTrue(menu.getSlot(2).getItem().isEmpty(), "scrap on the left should give nothing");
        }));
    }

    @GameTest
    public void anAnvilGivesBackWhatItDidNotUse(GameTestHelper helper) {
        run(helper, Blocks.ANVIL, bench -> {
            ItemStack broken = worked(new ItemStack(Items.IRON_SWORD), 7);
            broken.setDamageValue(broken.getMaxDamage());
            bench.player.setExperienceLevels(1);
            AnvilMenu menu = WorkshopGameTests.anvil(bench, broken.copy(), scrap(2));
            for (int slot = 0; slot < 36; slot++) {
                bench.player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            bench.shiftClick(menu, 2);
            bench.equal(bench.player.experienceLevel, 1, "levels with a full inventory");
            bench.equal(menu.getSlot(1).getItem().getCount(), 2, "scrap with a full inventory");
            bench.player.getInventory().clearContent();
            menu.removed(bench.player);
            bench.isTrue(ItemStack.matches(bench.carried(Items.IRON_SWORD), broken), "closing the anvil should give the sword back as it was");
            bench.equal(CurseCleanserGameTests.count(bench, Items.IRON_SWORD), 1, "swords after closing");
            bench.equal(CurseCleanserGameTests.count(bench, Items.NETHERITE_SCRAP), 2, "scrap after closing");

            bench.player.getInventory().clearContent();
            bench.player.setGameMode(GameType.CREATIVE);
            menu = WorkshopGameTests.anvil(bench, broken.copy(), scrap(2));
            bench.isTrue(ItemStack.matches(bench.pickUp(menu, 2), cleared(broken)), "the sword in creative mode");
            bench.equal(bench.player.experienceLevel, 1, "levels in creative mode");
            bench.equal(menu.getSlot(1).getItem().getCount(), 1, "scrap left in creative mode");
            menu.removed(bench.player);
            bench.equal(CurseCleanserGameTests.count(bench, Items.IRON_SWORD), 0, "swords after taking the result and closing");
        });
    }

    @GameTest
    public void scrapThatRepairsAnItemRepairsItFirst(GameTestHelper helper) {
        run(helper, Blocks.ANVIL, bench -> {
            if (CurseCleanserGameTests.olderVanillaPlus()) {
                return;
            }
            RepairOverride rule = new RepairOverride("minecraft:iron_sword", "minecraft:netherite_scrap", 1);
            Bench.with(Settings.REPAIR_OVERRIDES, List.of(rule), () -> {
                ItemStack damaged = worked(new ItemStack(Items.IRON_SWORD), 7);
                damaged.setDamageValue(100);
                bench.player.setExperienceLevels(1);
                AnvilMenu menu = WorkshopGameTests.anvil(bench, damaged, scrap(3));
                ItemStack repaired = bench.pickUp(menu, 2);
                bench.isTrue(repaired.getDamageValue() == 0 && repaired.get(DataComponents.REPAIR_COST) == 7, "repaired with its cost: " + repaired.getComponentsPatch());
                bench.equal(bench.player.experienceLevel, 1, "levels after the repair");
                menu = WorkshopGameTests.anvil(bench, repaired, menu.getSlot(1).getItem().copy());
                bench.equal(bench.pickUp(menu, 2).get(DataComponents.REPAIR_COST), 0, "cost once there is nothing to repair");
                bench.equal(menu.getSlot(1).getItem().getCount(), 1, "scrap left after both");
            });
        });
    }

    @GameTest
    public void theAnvilPriceIsASetting(GameTestHelper helper) {
        run(helper, Blocks.ANVIL, bench -> {
            if (CurseCleanserGameTests.olderVanillaPlus()) {
                return;
            }
            ItemStack sword = worked(new ItemStack(Items.IRON_SWORD), 7);
            Bench.with(Settings.SCRAP_ANVIL_COST, 30, () -> {
                bench.player.setExperienceLevels(80);
                AnvilMenu menu = WorkshopGameTests.anvil(bench, sword.copy(), scrap(2));
                bench.equal(menu.getCost(), 30, "price");
                bench.isTrue(!bench.pickUp(menu, 2).isEmpty(), "80 levels should be enough");
                // With Tax Free Levels 30 levels cost what the first 30 levels take, wherever the player stands.
                boolean flattened = FabricLoader.getInstance().isModLoaded("taxfreelevels");
                bench.equal(bench.player.experienceLevel, flattened ? 77 : 50, "levels left");
                bench.equal(menu.getSlot(1).getItem().getCount(), 1, "scrap left");
            });
            Bench.with(Settings.SCRAP_ANVIL_COST, 0, () -> {
                bench.player.setExperiencePoints(0);
                bench.player.setExperienceLevels(0);
                AnvilMenu menu = WorkshopGameTests.anvil(bench, sword.copy(), scrap(2));
                bench.isTrue(ItemStack.matches(bench.pickUp(menu, 2), cleared(sword)), "at a price of 0 anyone should get it");
                bench.equal(menu.getSlot(1).getItem().getCount(), 1, "scrap left when it is free");
            });
        });
    }

    @GameTest
    public void aNewNameGoesOnWithIt(GameTestHelper helper) {
        run(helper, Blocks.ANVIL, bench -> {
            if (CurseCleanserGameTests.olderVanillaPlus()) {
                return;
            }
            ItemStack sword = worked(new ItemStack(Items.IRON_SWORD), 7);
            bench.player.setExperienceLevels(39);
            AnvilMenu menu = WorkshopGameTests.anvil(bench, sword.copy(), scrap(2));
            menu.setItemName("Blade");
            bench.equal(menu.getCost(), 1, "price with a free name");
            Bench.with(Settings.FREE_RENAMES, false, () -> {
                menu.setItemName("Longer Blade");
                bench.equal(menu.getCost(), 2, "price with a paid name");
                ItemStack named = bench.pickUp(menu, 2);
                bench.equal(named.getHoverName().getString(), "Longer Blade", "the new name");
                bench.equal(named.get(DataComponents.REPAIR_COST), 0, "repair cost of the named sword");
                bench.equal(menu.getSlot(1).getItem().getCount(), 1, "scrap left");
                bench.equal(bench.player.experienceLevel, FabricLoader.getInstance().isModLoaded("taxfreelevels") ? 38 : 37, "levels left");

                AnvilMenu unnamed = WorkshopGameTests.anvil(bench, worked(named, 3), scrap(1));
                unnamed.setItemName("Longer Blade");
                bench.equal(unnamed.getCost(), 1, "price with the name it already has");
                unnamed.setItemName("");
                bench.isTrue(!bench.pickUp(unnamed, 2).has(DataComponents.CUSTOM_NAME), "an empty name should take the name off");
            });
            Bench.with(values -> values.with(Settings.FREE_RENAMES, false).with(Settings.SCRAP_ANVIL_COST, 39), () -> {
                AnvilMenu dearest = WorkshopGameTests.anvil(bench, sword.copy(), scrap(1));
                dearest.setItemName("Blade");
                bench.equal(dearest.getCost(), 39, "the highest price an anvil shows");
            });
        });
    }

    @GameTest
    public void whatHasNoCostIsRefused(GameTestHelper helper) {
        run(helper, Blocks.GRINDSTONE, bench -> {
            ItemStack fresh = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 2);
            ItemStack stacked = worked(new ItemStack(Items.COMPASS, 2), 3);
            for (ItemStack stack : List.of(fresh, stacked, worked(scrap(1), 3))) {
                bench.isTrue(CurseCleanserGameTests.grindstone(bench, stack.copy(), scrap(1)).getSlot(2).getItem().isEmpty(), stack + " above scrap");
                bench.isTrue(CurseCleanserGameTests.grindstone(bench, scrap(1), stack.copy()).getSlot(2).getItem().isEmpty(), stack + " below scrap");
                bench.isTrue(WorkshopGameTests.anvil(bench, stack.copy(), scrap(1)).getSlot(2).getItem().isEmpty(), stack + " in an anvil");
            }
        });
    }

    @GameTest
    public void theSettingTurnsItOff(GameTestHelper helper) {
        run(helper, Blocks.GRINDSTONE, bench -> {
            ItemStack sword = worked(new ItemStack(Items.IRON_SWORD), 7);
            boolean otherMod = CurseCleanserGameTests.olderVanillaPlus();
            Bench.with(Settings.SCRAP_CLEARS_COST, false, () -> {
                GrindstoneMenu menu = CurseCleanserGameTests.grindstone(bench, sword.copy(), scrap(1));
                bench.equal(menu.getSlot(1).mayPlace(scrap(1)), otherMod, "whether the grindstone takes scrap");
                bench.equal(!menu.getSlot(2).getItem().isEmpty(), otherMod, "whether the grindstone has a result");
                bench.equal(!WorkshopGameTests.anvil(bench, sword.copy(), scrap(1)).getSlot(2).getItem().isEmpty(), otherMod, "whether the anvil has a result");
            });
            // Turned off between seeing the result and taking it: still one scrap.
            GrindstoneMenu menu = CurseCleanserGameTests.grindstone(bench, sword.copy(), scrap(5));
            Bench.with(Settings.SCRAP_CLEARS_COST, false, () -> bench.isTrue(!bench.pickUp(menu, 2).isEmpty(), "the sword that was shown"));
            bench.equal(menu.getSlot(1).getItem().getCount(), 4, "scrap left");
        });
    }
}
