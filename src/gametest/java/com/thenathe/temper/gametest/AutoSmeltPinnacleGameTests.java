package com.thenathe.temper.gametest;

import com.thenathe.temper.EnchantmentDescriptions;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.behaviour.BehaviourPinnacles;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.Optional;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Auto-Smelt II, which gives a share of what Fortune IV on the same tool would have added. */
public class AutoSmeltPinnacleGameTests {
    private static final BlockPos MIDDLE = new BlockPos(3, 1, 3);
    private static final ResourceKey<Enchantment> AUTO_SMELT = CustomEnchantments.AUTO_SMELT.key();
    /** Fortune IV adds 0, 0, 1, 2, 3 or 4 to the one that an ore drops. */
    private static final double EXTRA = 10 / 6.0;

    private static void run(GameTestHelper helper, int percent, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(values -> values.with(BehaviourPinnacles.AUTO_SMELT_FORTUNE, true).with(Settings.AUTO_SMELT_FORTUNE_PERCENT, percent)
                    .with(Settings.SWAPPABLE_ENCHANTMENTS, true), () -> test.accept(bench));
        }
        helper.succeed();
    }

    private static ItemStack tool(Bench bench, Item item, int autoSmelt, int restingFortune) {
        ItemStack tool = bench.item(item, AUTO_SMELT, autoSmelt);
        if (restingFortune > 0) {
            EnchantmentSwaps.rest(tool, Enchantments.FORTUNE, restingFortune);
        }
        return tool;
    }

    /** How many of an item a block gives on average. Anything else it gives counts as none. */
    private static double average(Bench bench, ItemStack tool, Block block, Item expected, int rounds) {
        int total = 0;
        for (int i = 0; i < rounds; i++) {
            bench.hold(tool.copy());
            bench.helper.setBlock(MIDDLE, block);
            ItemStack drop = bench.mine(MIDDLE);
            total += drop.is(expected) ? drop.getCount() : 0;
        }
        return (double) total / rounds;
    }

    private static void near(Bench bench, double actual, double expected, double tolerance, String what) {
        bench.isTrue(Math.abs(actual - expected) <= tolerance, what + ": expected about " + expected + ", was " + actual);
    }

    private static void noBonus(Bench bench, ItemStack tool, String what) {
        bench.equal(average(bench, tool, Blocks.IRON_ORE, Items.IRON_INGOT, 60), 1.0, "ingots from an ore, " + what);
    }

    @GameTest
    public void bothAboveTheirMaximumGiveHalf(GameTestHelper helper) {
        run(helper, 50, bench -> {
            ItemStack pickaxe = tool(bench, Items.DIAMOND_PICKAXE, 2, 4);
            near(bench, average(bench, pickaxe, Blocks.IRON_ORE, Items.IRON_INGOT, 500), 1 + EXTRA / 2, 0.2, "ingots from an ore");
            near(bench, average(bench, pickaxe, Blocks.DIAMOND_ORE, Items.DIAMOND, 500), 1 + EXTRA / 2, 0.2, "diamonds, which no furnace takes");
            bench.equal(average(bench, pickaxe, Blocks.STONE, Items.STONE, 40), 1.0, "stone, which Fortune does nothing for");
            // Flint comes one time in ten, and every time with Fortune IV.
            near(bench, average(bench, tool(bench, Items.DIAMOND_SHOVEL, 2, 4), Blocks.GRAVEL, Items.FLINT, 400), 0.55, 0.15, "flint from gravel");
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, false, () -> near(bench,
                    average(bench, pickaxe, Blocks.IRON_ORE, Items.IRON_INGOT, 500), 1 + EXTRA / 2, 0.2, "ingots with swapping switched off"));
        });
    }

    @GameTest
    public void thePercentDecidesHowMuch(GameTestHelper helper) {
        run(helper, 100, bench -> {
            ItemStack pickaxe = tool(bench, Items.DIAMOND_PICKAXE, 2, 4);
            near(bench, average(bench, pickaxe, Blocks.IRON_ORE, Items.IRON_INGOT, 500), 1 + EXTRA, 0.4, "ingots with all of Fortune");
            Bench.with(Settings.AUTO_SMELT_FORTUNE_PERCENT, 0, () -> noBonus(bench, pickaxe, "with none of it"));
        });
    }

    @GameTest
    public void eitherOneBelowGivesNothing(GameTestHelper helper) {
        run(helper, 100, bench -> {
            noBonus(bench, tool(bench, Items.DIAMOND_PICKAXE, 1, 4), "Auto-Smelt I");
            noBonus(bench, tool(bench, Items.DIAMOND_PICKAXE, 2, 3), "Fortune III");
            noBonus(bench, tool(bench, Items.DIAMOND_PICKAXE, 2, 0), "no Fortune");
            ItemStack both = tool(bench, Items.DIAMOND_PICKAXE, 2, 4);
            Bench.with(BehaviourPinnacles.AUTO_SMELT_FORTUNE, false, () -> noBonus(bench, both, "the setting off"));
            Bench.with(CustomEnchantments.AUTO_SMELT.setting(), false, () -> bench.equal(
                    average(bench, both, Blocks.IRON_ORE, Items.RAW_IRON, 60), 1.0, "raw iron with Auto-Smelt switched off"));

            ItemStack fortune = bench.item(Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 4);
            EnchantmentSwaps.rest(fortune, AUTO_SMELT, 2);
            near(bench, average(bench, fortune, Blocks.IRON_ORE, Items.RAW_IRON, 500), 1 + EXTRA, 0.4, "raw iron while Fortune is the active one");
        });
    }

    private static ItemStack finished(Bench bench) {
        ItemStack pickaxe = bench.item(Items.DIAMOND_PICKAXE, Enchantments.EFFICIENCY, 5, Enchantments.UNBREAKING,
                bench.enchantment(Enchantments.UNBREAKING).value().getMaxLevel(), AUTO_SMELT, 1);
        EnchantmentSwaps.rest(pickaxe, Enchantments.FORTUNE, 3);
        return pickaxe;
    }

    private static ItemStack upgrade(Bench bench, ItemStack stack) {
        bench.player.setExperienceLevels(1000);
        return bench.pickUp(WorkshopGameTests.smithing(bench, stack), SmithingMenu.RESULT_SLOT);
    }

    @GameTest
    public void upgradesReachBothOnOneTool(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.SMITHING_TABLE);
        run(helper, 50, bench -> Bench.withUnbreakingLeftAlone(() -> {
            var registries = helper.getLevel().registryAccess();
            Bench.with(Settings.PINNACLE_PER_ITEM, 0, () -> {
                ItemStack pickaxe = finished(bench);
                for (int upgrades = 0; upgrades < 3; upgrades++) {
                    bench.isTrue(Pinnacle.isReady(pickaxe, registries), "it should be ready after " + upgrades + " upgrades");
                    pickaxe = upgrade(bench, pickaxe);
                }
                bench.equal(bench.level(pickaxe, AUTO_SMELT), 2, "Auto-Smelt without a limit");
                bench.equal(bench.resting(pickaxe, Enchantments.FORTUNE), 4, "Fortune at rest, without a limit");
                bench.equal(bench.level(pickaxe, Enchantments.EFFICIENCY), 6, "Efficiency without a limit");
                bench.isTrue(!Pinnacle.isReady(pickaxe, registries), "nothing should be left to raise");
            });
            Bench.with(Settings.PINNACLE_PER_ITEM, 1, () -> {
                ItemStack pickaxe = finished(bench);
                Pinnacle.raise(pickaxe, Optional.of(bench.enchantment(AUTO_SMELT)), registries, helper.getLevel().getRandom());
                pickaxe = upgrade(bench, pickaxe);
                bench.isTrue(bench.level(pickaxe, AUTO_SMELT) == 2 && bench.resting(pickaxe, Enchantments.FORTUNE) == 4,
                        "with a limit of one they should share the place");
            });
        }));
    }

    @GameTest
    public void withoutTheSettingItNeverGoesUp(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.SMITHING_TABLE);
        run(helper, 50, bench -> Bench.withUnbreakingLeftAlone(() -> Bench.with(
                values -> values.with(BehaviourPinnacles.AUTO_SMELT_FORTUNE, false).with(Settings.PINNACLE_PER_ITEM, 0), () -> {
            var registries = helper.getLevel().registryAccess();
            var random = helper.getLevel().getRandom();
            ItemStack pickaxe = upgrade(bench, finished(bench));
            bench.equal(bench.level(pickaxe, Enchantments.EFFICIENCY), 6, "Efficiency, the only one to raise");
            bench.equal(bench.level(pickaxe, AUTO_SMELT), 1, "Auto-Smelt after the upgrade");
            bench.isTrue(!Pinnacle.isReady(pickaxe, registries), "nothing should be left to raise");
            bench.isTrue(Pinnacle.raise(pickaxe, Optional.of(bench.enchantment(AUTO_SMELT)), registries, random).isEmpty(), "nor by name");

            ItemStack raisedBefore = bench.item(Items.DIAMOND_PICKAXE, AUTO_SMELT, 2);
            bench.isTrue(!Pinnacle.isPinnacle(raisedBefore), "one raised before the setting went off shouldn't count");
            bench.equal(EnchantmentDescriptions.of(raisedBefore, bench.enchantment(AUTO_SMELT), 2).size(), 1, "lines about it with the setting off");
        })));
    }

    @GameTest
    public void theCommandSetsItUp(GameTestHelper helper) {
        run(helper, 50, bench -> {
            ItemStack pickaxe = bench.hold(finished(bench));
            bench.command("temper pinnacle @s temper:auto_smelt");
            bench.command("temper pinnacle @s minecraft:fortune");
            bench.equal(bench.level(pickaxe, AUTO_SMELT), 2, "Auto-Smelt after the command");
            bench.equal(bench.resting(pickaxe, Enchantments.FORTUNE), 4, "Fortune after the command");
            bench.isTrue(Pinnacle.isPinnacle(pickaxe), "it should count as upgraded");
            bench.equal(EnchantmentDescriptions.of(pickaxe, bench.enchantment(AUTO_SMELT), 2).size(), 2, "lines about Auto-Smelt II");
        });
    }
}
