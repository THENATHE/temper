package com.thenathe.temper.gametest;

import com.thenathe.temper.Temper;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.durability.BrokenItems;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.leveling.EnchantmentProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleHistory;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

/**
 * Elytra joined to chestplates by Vanilla+ Features. Only meaningful with that mod in the test run (see
 * {@code -PotherMods} in build.gradle); without it these tests say they were skipped.
 */
public class VanillaPlusGameTests {
    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        if (!FabricLoader.getInstance().isModLoaded("vanilla_plus_features")) {
            Temper.LOGGER.info("Vanilla+ Features isn't here: skipped");
        } else {
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.ANVIL);
            try (Bench bench = new Bench(helper)) {
                bench.player.setExperienceLevels(100);
                test.accept(bench);
            }
        }
        helper.succeed();
    }

    private static AnvilMenu anvil(Bench bench, ItemStack left, ItemStack right) {
        AnvilMenu menu = bench.open(new AnvilMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
        menu.getSlot(0).set(left);
        menu.getSlot(1).set(right);
        return menu;
    }

    private static ItemStack join(Bench bench, ItemStack chestplate, ItemStack elytra) {
        ItemStack joined = bench.pickUp(anvil(bench, chestplate.copy(), elytra.copy()), 2);
        bench.isTrue(joined.has(DataComponents.GLIDER), "the anvil should join the elytra to the chestplate");
        return joined;
    }

    /** The chestplate that comes off, with the elytra left in the player's inventory. */
    private static ItemStack separate(Bench bench, ItemStack joined) {
        bench.player.getInventory().clearContent();
        GrindstoneMenu menu = bench.open(new GrindstoneMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
        menu.getSlot(0).set(joined.copy());
        return bench.pickUp(menu, 2);
    }

    private static ItemStack usedElytra(Bench bench) {
        ItemStack elytra = bench.item(Items.ELYTRA, Enchantments.UNBREAKING, 2);
        elytra.set(TemperComponents.PROGRESS, new EnchantmentProgress(Map.of(Enchantments.UNBREAKING, 41)));
        elytra.setDamageValue(12);
        return elytra;
    }

    private static ItemStack usedChestplate(Bench bench) {
        ItemStack chestplate = bench.item(Items.NETHERITE_CHESTPLATE, Enchantments.PROTECTION, 5, Enchantments.UNBREAKING, 5,
                Enchantments.MENDING, 1, Enchantments.THORNS, 2);
        chestplate.set(TemperComponents.PROGRESS, new EnchantmentProgress(Map.of(Enchantments.THORNS, 33)));
        chestplate.set(TemperComponents.PINNACLE_HISTORY, new PinnacleHistory(3));
        chestplate.setDamageValue(77);
        return chestplate;
    }

    @GameTest
    public void joiningAndSeparatingKeepsEverything(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack chestplate = usedChestplate(bench);
            ItemStack elytra = usedElytra(bench);
            ItemStack joined = join(bench, chestplate, elytra);
            for (var component : java.util.List.of(DataComponents.ENCHANTMENTS, TemperComponents.PROGRESS,
                    TemperComponents.PINNACLE_HISTORY, DataComponents.DAMAGE)) {
                bench.equal(joined.get(component), chestplate.get(component), component + " on the joined item");
            }
            bench.isTrue(Pinnacle.isPinnacle(joined), "the joined item should still count as upgraded");
            ItemStack back = separate(bench, joined);
            bench.isTrue(ItemStack.matches(back, chestplate), "chestplate should come back as it was: " + back.getComponentsPatch());
            ItemStack wings = bench.carried(Items.ELYTRA);
            bench.isTrue(ItemStack.matches(wings, elytra), "elytra should come back as it was: " + wings.getComponentsPatch());
        });
    }

    private static void fly(Bench bench, ItemStack worn, int seconds) {
        bench.player.setItemSlot(EquipmentSlot.CHEST, worn);
        bench.player.setOnGround(false);
        bench.player.startFallFlying();
        for (int tick = 0; tick < seconds * 20; tick++) {
            bench.player.setOnGround(false);
            if (!bench.player.isFallFlying()) {
                bench.player.startFallFlying();
            }
            bench.player.doTick();
        }
    }

    @GameTest
    public void flyingWearsAndTeachesSlowly(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack joined = join(bench, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 1), new ItemStack(Items.ELYTRA));
            fly(bench, joined, 300);
            int wear = joined.getDamageValue();
            int points = Bench.points(joined, Enchantments.PROTECTION);
            Temper.LOGGER.info("300 s of flight: {} wear, {} progress", wear, points);
            bench.isTrue(wear > 280 && wear <= 300, "five minutes of flight should wear about 300, wore " + wear);
            bench.isTrue(points > 8 && points < 60, "five minutes of flight should teach about 30, taught " + points);

            ItemStack lasting = join(bench, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.UNBREAKING, 5), new ItemStack(Items.ELYTRA));
            fly(bench, lasting, 60);
            bench.equal(lasting.getDamageValue(), 0, "wear from flying with Unbreaking V");

            bench.player.stopFallFlying();
            bench.player.setOnGround(true);
            int before = Bench.points(joined, Enchantments.PROTECTION);
            bench.player.setItemSlot(EquipmentSlot.CHEST, joined);
            joined.hurtAndBreak(4, bench.player, EquipmentSlot.CHEST);
            bench.isTrue(Bench.points(joined, Enchantments.PROTECTION) >= before + 4, "hits should teach the joined item in full");
        });
    }

    @GameTest
    public void flightStopsAtTheLastPoint(GameTestHelper helper) {
        run(helper, bench -> {
            for (MendingMode mode : MendingMode.values()) {
                Bench.with(Settings.MENDING, mode, () -> {
                    ItemStack joined = join(bench, bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.MENDING, 1), new ItemStack(Items.ELYTRA));
                    joined.setDamageValue(joined.getMaxDamage() - 4);
                    fly(bench, joined, 12);
                    bench.equal(joined.getMaxDamage() - joined.getDamageValue(), 1, "durability left after flying it out in mode " + mode);
                    bench.isTrue(!BrokenItems.looksBroken(joined), "with one point left it still protects, so it isn't broken");
                    joined.hurtAndBreak(3, bench.player, EquipmentSlot.CHEST);
                    bench.equal(joined.isEmpty(), mode != MendingMode.KEEPS, "gone after a hit in mode " + mode);
                    if (mode == MendingMode.KEEPS) {
                        bench.isTrue(BrokenItems.isBroken(joined), "it should be broken");
                        fly(bench, joined, 3);
                        bench.isTrue(!bench.player.isFallFlying() || joined.getDamageValue() == joined.getMaxDamage(), "a broken one shouldn't wear");
                        ItemStack repaired = bench.pickUp(anvil(bench, joined.copy(), new ItemStack(Items.DIAMOND, 3)), 2);
                        bench.equal(repaired.getDamageValue(), 0, "damage after repairing it with three diamonds");
                        bench.isTrue(repaired.has(DataComponents.GLIDER), "the repaired item should keep its wings");
                        ItemStack back = separate(bench, joined);
                        bench.isTrue(BrokenItems.isBroken(back), "a broken one should come apart, still broken");
                        bench.isTrue(!bench.carried(Items.ELYTRA).isEmpty(), "and give its elytra back");
                    }
                });
            }
        });
    }

    @GameTest
    public void joinedChestplateTakesAnUpgrade(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack elytra = usedElytra(bench);
            ItemStack joined = join(bench, WorkshopGameTests.maxedChestplate(bench), elytra);
            bench.isTrue(Pinnacle.isReady(joined, helper.getLevel().registryAccess()), "a joined chestplate should be ready");
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.SMITHING_TABLE);
            bench.player.setExperienceLevels(30);
            // Joining may have left the bar partly filled, which Tax Free Levels counts.
            bench.player.setExperiencePoints(0);
            ItemStack upgraded = bench.pickUp(WorkshopGameTests.smithing(bench, joined), 3);
            bench.equal(bench.level(upgraded, Enchantments.PROTECTION), 5, "Protection on the joined item");
            bench.equal(bench.player.experienceLevel, 0, "levels left");
            bench.isTrue(upgraded.has(DataComponents.GLIDER) && !Pinnacle.isPreview(upgraded), "it should keep its wings");
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.GRINDSTONE);
            ItemStack back = separate(bench, upgraded);
            bench.equal(bench.level(back, Enchantments.PROTECTION), 5, "Protection after taking it apart");
            bench.equal(back.get(TemperComponents.PINNACLE_HISTORY), new PinnacleHistory(1), "count of upgrades after taking it apart");
            bench.isTrue(!back.has(DataComponents.GLIDER) && ItemStack.matches(bench.carried(Items.ELYTRA), elytra), "the elytra should come off whole");
        });
    }

    @GameTest
    public void anvilRulesOfBothModsHold(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack joined = join(bench, usedChestplate(bench), usedElytra(bench));
            AnvilMenu menu = anvil(bench, joined.copy(), new ItemStack(Items.DIAMOND, 5));
            bench.equal(menu.getCost(), 0, "cost of repairing the joined item");
            ItemStack repaired = bench.pickUp(menu, 2);
            bench.equal(repaired.getDamageValue(), 0, "damage of the joined item after a diamond");
            bench.equal(menu.getSlot(1).getItem().getCount(), 4, "diamonds left");
            bench.equal(repaired.get(DataComponents.CUSTOM_DATA), joined.get(DataComponents.CUSTOM_DATA), "the stored elytra after a repair");

            menu = anvil(bench, joined.copy(), ItemStack.EMPTY);
            menu.setItemName("Skyplate");
            ItemStack named = bench.pickUp(menu, 2);
            bench.isTrue(named.getHoverName().getString().equals("Skyplate") && named.has(DataComponents.GLIDER), "a joined item can be renamed");

            menu = anvil(bench, new ItemStack(Items.NETHERITE_CHESTPLATE), joined.copy());
            bench.isTrue(menu.getSlot(2).getItem().isEmpty(), "a joined item on the right is still refused");

            ItemStack worked = new ItemStack(Items.DIAMOND_SWORD);
            worked.set(DataComponents.REPAIR_COST, 7);
            ItemStack fresh = bench.pickUp(anvil(bench, worked, new ItemStack(Items.NETHERITE_SCRAP)), 2);
            bench.equal(fresh.getOrDefault(DataComponents.REPAIR_COST, -1), 0, "repair cost after netherite scrap");

            ItemStack first = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 2);
            first.set(TemperComponents.PROGRESS, new EnchantmentProgress(Map.of(Enchantments.PROTECTION, 5)));
            ItemStack firstJoined = join(bench, first, new ItemStack(Items.ELYTRA));
            ItemStack combined = bench.pickUp(anvil(bench, firstJoined, first.copy()), 2);
            bench.equal(Bench.points(combined, Enchantments.PROTECTION), 10, "progress of a joined item combined with a chestplate");
            bench.isTrue(combined.has(DataComponents.GLIDER), "the combined item should keep its wings");
        });
    }
}
