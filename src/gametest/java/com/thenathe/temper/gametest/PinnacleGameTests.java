package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.config.TemperConfig;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

/** How many pinnacle levels an item can have, and the commands that go past that. */
public class PinnacleGameTests {
    private static final BlockPos WORKPLACE = new BlockPos(2, 1, 3);

    private static ItemStack maxedSword(Bench bench) {
        return bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 3, Enchantments.SWEEPING_EDGE, 3,
                Enchantments.UNBREAKING, 5);
    }

    private static int raised(ItemStack stack) {
        return (int) EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().stream()
                .filter(entry -> entry.getIntValue() > entry.getKey().value().getMaxLevel()).count();
    }

    private static ItemStack upgrade(Bench bench, ItemStack stack) {
        bench.player.setExperienceLevels(100);
        return bench.pickUp(WorkshopGameTests.smithing(bench, stack), SmithingMenu.RESULT_SLOT);
    }

    @GameTest
    public void anItemTakesAsManyAsTheSettingAllows(GameTestHelper helper) {
        helper.setBlock(WORKPLACE, Blocks.SMITHING_TABLE);
        try (Bench bench = new Bench(helper)) {
            Bench.withUnbreakingLeftAlone(() -> {
                Bench.with(Settings.PINNACLE_PER_ITEM, 2, () -> {
                    ItemStack sword = maxedSword(bench);
                    for (int upgrades = 1; upgrades <= 4; upgrades++) {
                        sword = upgrade(bench, sword);
                        bench.equal(raised(sword), Math.min(2, upgrades), "raised enchantments with a limit of 2 after upgrade " + upgrades);
                    }
                });
                Bench.with(Settings.PINNACLE_PER_ITEM, 0, () -> {
                    ItemStack sword = maxedSword(bench);
                    for (int upgrades = 1; upgrades <= 3; upgrades++) {
                        sword = upgrade(bench, sword);
                        bench.equal(raised(sword), upgrades, "raised enchantments without a limit after upgrade " + upgrades);
                    }
                    bench.isTrue(!Pinnacle.isReady(sword, helper.getLevel().registryAccess()), "nothing should be left to raise");
                    bench.isTrue(upgrade(bench, sword).isEmpty(), "the smithing table should refuse it");
                });
            });
        }
        helper.succeed();
    }

    @GameTest
    public void theCommandGoesPastTheLimit(GameTestHelper helper) {
        helper.setBlock(WORKPLACE, Blocks.SMITHING_TABLE);
        try (Bench bench = new Bench(helper)) {
            Bench.withUnbreakingLeftAlone(() -> Bench.with(Settings.PINNACLE_PER_ITEM, 1, () -> {
                ItemStack sword = bench.hold(maxedSword(bench));
                sword.set(TemperComponents.PROGRESS, UseProgress.NONE);
                bench.command("temper pinnacle");
                bench.equal(raised(sword), 1, "raised after the command");
                bench.command("temper pinnacle");
                bench.equal(raised(sword), 2, "raised after using it again");
                bench.isTrue(!sword.has(TemperComponents.PINNACLE_HISTORY), "the command shouldn't make upgrades dearer");

                ItemStack moved = upgrade(bench, sword.copy());
                bench.equal(raised(moved), 2, "raised after a smithing upgrade moved one");
                bench.isTrue(!moved.get(DataComponents.ENCHANTMENTS)
                        .equals(sword.get(DataComponents.ENCHANTMENTS)), "the upgrade should have moved one");

                bench.command("temper pinnacle");
                bench.equal(raised(sword), 3, "raised after a third time");
                ItemStack before = sword.copy();
                bench.command("temper pinnacle");
                bench.isTrue(ItemStack.matches(sword, before), "with nothing left the command should change nothing");
            }));
        }
        helper.succeed();
    }

    @GameTest
    public void theCommandRaisesTheOneItIsTold(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack sword = bench.hold(bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 1, Enchantments.LOOTING, 2, Enchantments.MENDING, 1));
            bench.command("temper pinnacle @s minecraft:looting");
            bench.equal(bench.level(sword, Enchantments.LOOTING), 4, "Looting");
            bench.equal(bench.level(sword, Enchantments.SHARPNESS), 1, "Sharpness, which wasn't named");
            ItemStack before = sword.copy();
            bench.command("temper pinnacle @s minecraft:looting");
            bench.command("temper pinnacle @s minecraft:smite");
            bench.isTrue(ItemStack.matches(sword, before), "neither a raised one nor one that isn't there can be raised");
            bench.command("temper pinnacle @s minecraft:mending");
            boolean hasLevels = TemperConfig.get(Settings.MENDING).hasLevels();
            int top = TemperConfig.get(Settings.MENDING) == MendingMode.GROWS ? 3 : 2;
            if (TemperConfig.get(Settings.MENDING) != MendingMode.OFF) {
                bench.equal(bench.level(sword, Enchantments.MENDING), hasLevels ? top : 1, "Mending");
            }

            EnchantmentSwaps.rest(sword, Enchantments.SMITE, 2);
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> bench.command("temper pinnacle @s minecraft:smite"));
            bench.equal(bench.resting(sword, Enchantments.SMITE), 6, "Smite at rest, raised by name");
        }
        helper.succeed();
    }

    private static Map<String, Integer> levels(ItemStack stack) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().stream()
                .collect(Collectors.toMap(entry -> entry.getKey().getRegisteredName().replace("minecraft:", ""), entry -> entry.getIntValue()));
    }

    @GameTest
    public void maxBringsEverythingToItsMaximum(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            ItemStack sword = bench.hold(bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, 1, Enchantments.LOOTING, 4, Enchantments.KNOCKBACK, 1));
            EnchantmentSwaps.rest(sword, Enchantments.SMITE, 2);
            sword.hurtAndBreak(3, bench.player, EquipmentSlot.MAINHAND);
            bench.command("temper max");
            bench.equal(levels(sword), Map.of("sharpness", 5, "looting", 4, "knockback", 2), "levels after max");
            bench.equal(bench.resting(sword, Enchantments.SMITE), 5, "Smite at rest after max");
            bench.equal(Bench.points(sword, Enchantments.SHARPNESS), 0, "progress left after max");

            bench.command("temper max full");
            bench.equal(levels(sword), Map.of("sharpness", 5, "looting", 4, "knockback", 2, "sweeping_edge", 3, "unbreaking", 5), "levels after max full");

            ItemStack plain = bench.hold(new ItemStack(Items.STICK));
            bench.command("temper max full");
            bench.isTrue(ItemStack.matches(plain, new ItemStack(Items.STICK)), "a stick should be left alone");
        }
        helper.succeed();
    }

    @GameTest
    public void maxFullMakesAnythingReadyForAnUpgrade(GameTestHelper helper) {
        try (Bench bench = new Bench(helper)) {
            for (Item item : List.of(Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.TRIDENT, Items.BOW, Items.CROSSBOW, Items.MACE,
                    Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.FISHING_ROD)) {
                ItemStack stack = bench.hold(new ItemStack(item));
                bench.command("temper max full @s");
                bench.isTrue(Pinnacle.isReady(stack, helper.getLevel().registryAccess()), stack + " should be ready, but has " + levels(stack));
                bench.equal(raised(stack), 0, "pinnacle levels on " + stack);
                for (Holder<Enchantment> enchantment : EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet()) {
                    bench.isTrue(!enchantment.is(EnchantmentTags.CURSE), "no curses on " + stack);
                }
            }
        }
        helper.succeed();
    }
}
