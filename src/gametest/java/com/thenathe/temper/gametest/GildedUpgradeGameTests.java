package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.gilded.GildedUpgrade;
import com.thenathe.temper.leveling.ItemProgress;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.pinnacle.PinnacleHistory;
import com.thenathe.temper.pinnacle.PinnacleTemplate;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Gold gear made netherite in one step, with everything on it. */
public class GildedUpgradeGameTests {
    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    private static void runAtSmithingTable(GameTestHelper helper, Consumer<Bench> test) {
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.SMITHING_TABLE);
        run(helper, test);
    }

    static SmithingMenu smithing(Bench bench, ItemStack base) {
        SmithingMenu menu = bench.open(new SmithingMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
        menu.getSlot(SmithingMenu.TEMPLATE_SLOT).set(new ItemStack(GildedUpgrade.TEMPLATE, 2));
        menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.NETHERITE_INGOT, 2));
        menu.getSlot(SmithingMenu.BASE_SLOT).set(base);
        return menu;
    }

    private static ItemStack storiedChestplate(Bench bench) {
        ItemStack gold = bench.item(Items.GOLDEN_CHESTPLATE, Enchantments.PROTECTION, 5, Enchantments.THORNS, 1, Enchantments.UNBREAKING, 4);
        EnchantmentSwaps.rest(gold, Enchantments.BLAST_PROTECTION, 3);
        gold.set(TemperComponents.PINNACLE_HISTORY, new PinnacleHistory(2));
        gold.set(DataComponents.CUSTOM_NAME, Component.literal("Old Friend"));
        var registries = bench.helper.getLevel().registryAccess();
        gold.set(DataComponents.TRIM, new ArmorTrim(registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.AMETHYST),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.WARD)));
        int half = ItemProgress.pointsNeeded(gold, bench.enchantment(Enchantments.THORNS), 2) / 2;
        gold.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.THORNS, half)));
        gold.setDamageValue(30);
        return gold;
    }

    @GameTest
    public void goldBecomesNetheriteWithEverythingOnIt(GameTestHelper helper) {
        runAtSmithingTable(helper, bench -> {
            ItemStack gold = storiedChestplate(bench);
            SmithingMenu menu = smithing(bench, gold.copy());
            ItemStack netherite = bench.pickUp(menu, 3);
            bench.isTrue(netherite.is(Items.NETHERITE_CHESTPLATE), "the result: " + netherite);
            for (var component : List.of(DataComponents.ENCHANTMENTS, DataComponents.CUSTOM_NAME, DataComponents.TRIM,
                    DataComponents.DAMAGE, TemperComponents.RESTING_ENCHANTMENTS, TemperComponents.PINNACLE_HISTORY)) {
                bench.equal(netherite.get(component), gold.get(component), component + " after the upgrade");
            }
            var thorns = bench.enchantment(Enchantments.THORNS);
            double before = (double) Bench.points(gold, Enchantments.THORNS) / ItemProgress.pointsNeeded(gold, thorns, 2);
            double after = (double) Bench.points(netherite, Enchantments.THORNS) / ItemProgress.pointsNeeded(netherite, thorns, 2);
            bench.isTrue(Math.abs(before - after) < 0.02, "the bar of Thorns was at " + before + " and is at " + after);
            bench.equal(menu.getSlot(0).getItem().getCount(), 1, "templates left");
            bench.equal(menu.getSlot(1).getItem().isEmpty(), true, "gold left");
            bench.equal(menu.getSlot(2).getItem().getCount(), 1, "ingots left");
        });
    }

    @GameTest
    public void otherGearAndTemplatesAreLeftAlone(GameTestHelper helper) {
        runAtSmithingTable(helper, bench -> {
            bench.isTrue(smithing(bench, new ItemStack(Items.IRON_SWORD)).getSlot(3).getItem().isEmpty(), "iron can't be upgraded");
            SmithingMenu menu = smithing(bench, new ItemStack(Items.GOLDEN_SWORD));
            bench.isTrue(menu.getSlot(3).getItem().is(Items.NETHERITE_SWORD), "gold can");
            menu.getSlot(0).set(new ItemStack(PinnacleTemplate.ITEM));
            bench.isTrue(menu.getSlot(3).getItem().isEmpty(), "a pinnacle template with an ingot makes nothing");
            menu.getSlot(0).set(new ItemStack(GildedUpgrade.TEMPLATE));
            menu.getSlot(2).set(new ItemStack(Items.ECHO_SHARD));
            bench.isTrue(menu.getSlot(3).getItem().isEmpty(), "a gilded template with an echo shard makes nothing");
            Bench.with(Settings.GILDED_UPGRADE, false,
                    () -> bench.isTrue(smithing(bench, new ItemStack(Items.GOLDEN_SWORD)).getSlot(3).getItem().isEmpty(), "nothing with the setting off"));
        });
    }

    @GameTest
    public void aQuarterOfBastionTreasureChestsHoldATemplate(GameTestHelper helper) {
        var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(BuiltInLootTables.BASTION_TREASURE);
        LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        int found = 0;
        for (int chest = 0; chest < 1000; chest++) {
            found += table.getRandomItems(params).stream().filter(stack -> stack.is(GildedUpgrade.TEMPLATE)).mapToInt(ItemStack::getCount).sum();
        }
        helper.assertTrue(found > 180 && found < 320, "templates in 1000 chests: " + found);
        helper.succeed();
    }
}
