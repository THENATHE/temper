package com.thenathe.temper.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.enchantment.CustomEnchantments;
import com.thenathe.temper.leveling.ProgressSource;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.pinnacle.Pinnacle;
import com.thenathe.temper.pinnacle.PinnacleHistory;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import com.thenathe.temper.table.TableChoice.Status;
import com.thenathe.temper.table.TemperTableMenu;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Enchantments that exclude each other on one item, with one active and the others at rest. */
public class SwappingGameTests {
    private static final BlockPos WORKPLACE = new BlockPos(2, 1, 3);
    private static final BlockPos ORE = new BlockPos(2, 2, 3);

    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> test.accept(bench));
        }
        helper.succeed();
    }

    private static ItemStack pickaxe(Bench bench) {
        ItemStack pickaxe = bench.item(Items.DIAMOND_PICKAXE, Enchantments.EFFICIENCY, 2, Enchantments.FORTUNE, 2);
        EnchantmentSwaps.rest(pickaxe, Enchantments.SILK_TOUCH, 1);
        pickaxe.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.EFFICIENCY, 4, Enchantments.FORTUNE, 5)));
        return bench.hold(pickaxe);
    }

    private static void swapHeld(Bench bench, ResourceKey<Enchantment> key) {
        EnchantmentSwaps.request(bench.player, 0, EnchantmentSwaps.HELD, bench.enchantment(key));
    }

    @GameTest
    public void onlyTheActiveOneWorksAndEarns(GameTestHelper helper) {
        run(helper, bench -> Bench.with(Settings.PROGRESS_SOURCE, ProgressSource.WEAR, () -> {
            ItemStack pickaxe = pickaxe(bench);
            helper.setBlock(ORE, Blocks.DIAMOND_ORE);
            bench.isTrue(bench.mine(ORE).is(Items.DIAMOND), "with Fortune active the ore should give diamonds");
            bench.equal(Bench.points(pickaxe, Enchantments.FORTUNE), 6, "progress of Fortune after a block");

            swapHeld(bench, Enchantments.SILK_TOUCH);
            bench.equal(bench.level(pickaxe, Enchantments.FORTUNE), 0, "Fortune while it rests");
            bench.equal(bench.resting(pickaxe, Enchantments.FORTUNE), 2, "level of Fortune at rest");
            helper.setBlock(ORE, Blocks.DIAMOND_ORE);
            bench.isTrue(bench.mine(ORE).is(Items.DIAMOND_ORE), "with Silk Touch active the ore should drop itself");
            bench.equal(Bench.points(pickaxe, Enchantments.FORTUNE), 6, "progress of Fortune after a block while it rests");
            bench.equal(Bench.points(pickaxe, Enchantments.EFFICIENCY), 6, "progress of Efficiency after two blocks");

            swapHeld(bench, Enchantments.FORTUNE);
            bench.equal(bench.level(pickaxe, Enchantments.FORTUNE), 2, "Fortune back again");
            bench.equal(Bench.points(pickaxe, Enchantments.FORTUNE), 6, "progress of Fortune back again");
            bench.equal(bench.resting(pickaxe, Enchantments.SILK_TOUCH), 1, "Silk Touch at rest again");
        }));
    }

    @GameTest
    public void aSwapThatIsNotPossibleChangesNothing(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack pickaxe = pickaxe(bench);
            ItemStack before = pickaxe.copy();
            swapHeld(bench, Enchantments.LOOTING);
            swapHeld(bench, Enchantments.FORTUNE);
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, false, () -> {
                swapHeld(bench, Enchantments.SILK_TOUCH);
                bench.isTrue(EnchantmentSwaps.choices(pickaxe, helper.getLevel().registryAccess()).isEmpty(), "nothing should be on offer while it is off");
                bench.isTrue(!EnchantmentSwaps.canShareItem(bench.enchantment(Enchantments.FORTUNE), bench.enchantment(Enchantments.SILK_TOUCH)),
                        "nor should an item take both");
            });

            InventoryMenu menu = bench.player.inventoryMenu;
            int held = InventoryMenu.USE_ROW_SLOT_START + bench.player.getInventory().getSelectedSlot();
            var silkTouch = bench.enchantment(Enchantments.SILK_TOUCH);
            for (int slot : new int[] {-999, -2, 0, held + 1, menu.slots.size(), Integer.MAX_VALUE}) {
                EnchantmentSwaps.request(bench.player, menu.containerId, slot, silkTouch);
            }
            EnchantmentSwaps.request(bench.player, menu.containerId + 1, held, silkTouch);
            bench.player.setGameMode(GameType.SPECTATOR);
            swapHeld(bench, Enchantments.SILK_TOUCH);
            bench.player.setGameMode(GameType.SURVIVAL);
            bench.isTrue(ItemStack.matches(bench.player.getMainHandItem(), before), "the pickaxe should be as it was");

            EnchantmentSwaps.request(bench.player, menu.containerId, held, silkTouch);
            bench.equal(bench.level(bench.player.getMainHandItem(), Enchantments.SILK_TOUCH), 1, "Silk Touch after swapping in the inventory");

            helper.setBlock(WORKPLACE, Blocks.SMITHING_TABLE);
            ItemStack chestplate = WorkshopGameTests.maxedChestplate(bench);
            EnchantmentSwaps.rest(chestplate, Enchantments.FIRE_PROTECTION, 2);
            SmithingMenu smithing = WorkshopGameTests.smithing(bench, chestplate);
            EnchantmentSwaps.request(bench.player, smithing.containerId, SmithingMenu.RESULT_SLOT, bench.enchantment(Enchantments.FIRE_PROTECTION));
            bench.equal(bench.level(smithing.getSlot(SmithingMenu.RESULT_SLOT).getItem(), Enchantments.PROTECTION), 4, "Protection on a result nobody has taken");
        });
    }

    @GameTest
    public void theTableAddsAnExcludedOneAtRest(GameTestHelper helper) {
        run(helper, bench -> {
            bench.player.setGameMode(GameType.CREATIVE);
            TemperTableMenu menu = WorkshopGameTests.openTable(bench, 0, true);
            menu.getSlot(TemperTableMenu.ITEM_SLOT).set(bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 3));
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, false, () -> bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SMITE),
                    Status.CONFLICTING, "Smite beside Sharpness, switched off"));
            menu.choose(bench.player, bench.enchantment(Enchantments.SMITE));
            ItemStack sword = menu.getSlot(TemperTableMenu.ITEM_SLOT).getItem();
            bench.equal(bench.level(sword, Enchantments.SHARPNESS), 3, "Sharpness after adding Smite");
            bench.equal(bench.level(sword, Enchantments.SMITE), 0, "Smite as an active enchantment");
            bench.equal(bench.resting(sword, Enchantments.SMITE), 1, "Smite at rest");
            bench.equal(WorkshopGameTests.status(bench, menu, Enchantments.SMITE), Status.RESTING, "Smite once it is there");

            menu.getSlot(TemperTableMenu.INGREDIENT_SLOT).set(new ItemStack(Items.BOOK));
            menu.choose(bench.player, bench.enchantment(Enchantments.SHARPNESS));
            sword = menu.getSlot(TemperTableMenu.ITEM_SLOT).getItem();
            bench.equal(bench.level(sword, Enchantments.SMITE), 1, "Smite once Sharpness has moved to a book");
            bench.isTrue(!sword.has(TemperComponents.RESTING_ENCHANTMENTS), "nothing should be left at rest");
        });
    }

    @GameTest
    public void theAnvilBringsExcludedOnesOverAtRest(GameTestHelper helper) {
        helper.setBlock(WORKPLACE, Blocks.ANVIL);
        run(helper, bench -> {
            bench.player.setExperienceLevels(50);
            ItemStack first = bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 6, Enchantments.LOOTING, 1);
            ItemStack second = bench.item(Items.DIAMOND_SWORD, Enchantments.SMITE, 4, Enchantments.UNBREAKING, 2);
            EnchantmentSwaps.rest(second, Enchantments.BANE_OF_ARTHROPODS, 2);
            second.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.SMITE, 8, Enchantments.BANE_OF_ARTHROPODS, 3)));
            ItemStack combined = bench.pickUp(WorkshopGameTests.anvil(bench, first.copy(), second.copy()), 2);
            bench.equal(bench.level(combined, Enchantments.SHARPNESS), 6, "Sharpness of the first sword, above its maximum");
            bench.equal(bench.level(combined, Enchantments.UNBREAKING), 2, "Unbreaking of the second sword");
            bench.equal(bench.resting(combined, Enchantments.SMITE), 4, "Smite at rest");
            bench.equal(bench.resting(combined, Enchantments.BANE_OF_ARTHROPODS), 2, "Bane of Arthropods at rest");
            bench.equal(Bench.points(combined, Enchantments.SMITE), 8, "progress of Smite");

            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, false, () -> {
                ItemStack plain = bench.item(Items.DIAMOND_SWORD, Enchantments.LOOTING, 1);
                ItemStack kept = bench.pickUp(WorkshopGameTests.anvil(bench, combined.copy(), plain), 2);
                bench.equal(kept.get(TemperComponents.RESTING_ENCHANTMENTS), combined.get(TemperComponents.RESTING_ENCHANTMENTS),
                        "what rests, after combining while swapping is off");
            });

            Bench.with(Settings.FREE_RENAMES, false, () -> {
                ItemStack restingOnly = new ItemStack(Items.DIAMOND_SWORD);
                EnchantmentSwaps.rest(restingOnly, Enchantments.SMITE, 3);
                AnvilMenu anvil = WorkshopGameTests.anvil(bench, bench.item(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 2), restingOnly);
                anvil.setItemName("Edge");
                ItemStack renamed = bench.pickUp(anvil, 2);
                bench.equal(renamed.getHoverName().getString(), "Edge", "name of the renamed sword");
                bench.equal(bench.resting(renamed, Enchantments.SMITE), 0, "Smite on a sword that was only renamed");
                bench.equal(bench.resting(anvil.getSlot(1).getItem(), Enchantments.SMITE), 3, "Smite on the sword left in the anvil");
            });

            GrindstoneMenu grindstone = bench.open(new GrindstoneMenu(Bench.nextMenuId(), bench.player.getInventory(), bench.access()));
            helper.setBlock(WORKPLACE, Blocks.GRINDSTONE);
            grindstone.getSlot(0).set(combined.copy());
            ItemStack ground = bench.pickUp(grindstone, 2);
            bench.isTrue(!ground.has(TemperComponents.RESTING_ENCHANTMENTS) && !ground.isEnchanted(), "a grindstone should take off what rests too");
        });
    }

    @GameTest
    public void restingOnesAtTheirMaximumFollowARaisedOne(GameTestHelper helper) {
        helper.setBlock(WORKPLACE, Blocks.SMITHING_TABLE);
        run(helper, bench -> Bench.withUnbreakingLeftAlone(() -> Bench.with(Settings.PINNACLE_PER_ITEM, 1, () -> {
            ItemStack sword = bench.item(Items.DIAMOND_SWORD, Enchantments.SMITE, 6, Enchantments.LOOTING, 3,
                    Enchantments.SWEEPING_EDGE, 3, Enchantments.UNBREAKING, 5);
            EnchantmentSwaps.rest(sword, Enchantments.BANE_OF_ARTHROPODS, 5);
            EnchantmentSwaps.rest(sword, Enchantments.SHARPNESS, 5);
            sword.set(TemperComponents.PINNACLE_HISTORY, new PinnacleHistory(1));
            for (int upgrade = 0; upgrade < 2; upgrade++) {
                bench.player.setExperienceLevels(100);
                bench.player.getInventory().clearContent();
                sword = bench.pickUp(WorkshopGameTests.smithing(bench, sword), 3);
            }
            bench.equal(bench.level(sword, Enchantments.SMITE), 6, "Smite after three upgrades");
            bench.equal(bench.resting(sword, Enchantments.BANE_OF_ARTHROPODS), 6, "Bane of Arthropods after three upgrades");
            bench.equal(bench.resting(sword, Enchantments.SHARPNESS), 6, "Sharpness after three upgrades");

            bench.player.setExperienceLevels(100);
            sword = bench.pickUp(WorkshopGameTests.smithing(bench, sword), 3);
            bench.equal(bench.level(sword, Enchantments.SMITE) + bench.resting(sword, Enchantments.BANE_OF_ARTHROPODS)
                    + bench.resting(sword, Enchantments.SHARPNESS), 15, "levels of the three after a fourth upgrade");
            bench.equal(bench.level(sword, Enchantments.LOOTING) + bench.level(sword, Enchantments.SWEEPING_EDGE), 7, "levels of the other two");
        })));
    }

    /** An item as version 0.1.0 saved it. */
    @GameTest
    public void anItemFromTheFirstVersionLoadsUnchanged(GameTestHelper helper) {
        run(helper, bench -> {
            String saved = """
                    {id: "minecraft:diamond_sword", count: 1, components: {
                    "minecraft:enchantments": {"minecraft:sharpness": 6, "minecraft:mending": 1, "minecraft:unbreaking": 4},
                    "minecraft:damage": 40,
                    "temper:progress": {points: {"minecraft:unbreaking": 17, "gone:enchantment": 3}},
                    "temper:pinnacle_history": {upgrades: 2}}}""";
            var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            ItemStack sword;
            try {
                sword = ItemStack.CODEC.parse(ops, TagParser.parseCompoundFully(saved)).getOrThrow();
            } catch (CommandSyntaxException problem) {
                throw new AssertionError(problem);
            }
            bench.equal(bench.level(sword, Enchantments.SHARPNESS), 6, "Sharpness");
            bench.equal(Bench.points(sword, Enchantments.UNBREAKING), 17, "progress of Unbreaking");
            bench.equal(sword.get(TemperComponents.PINNACLE_HISTORY), new PinnacleHistory(2), "count of upgrades");
            bench.isTrue(Pinnacle.isPinnacle(sword), "it should count as upgraded");
            ItemStack again = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, sword).getOrThrow()).getOrThrow();
            bench.isTrue(ItemStack.matches(sword, again), "it should be saved as it was loaded");
            bench.player.setItemSlot(EquipmentSlot.MAINHAND, sword);
            sword.hurtAndBreak(1, bench.player, EquipmentSlot.MAINHAND);
            bench.equal(Bench.points(sword, Enchantments.UNBREAKING), 18, "progress of Unbreaking after a hit");
        });
    }

    private static ItemStack cleavingAxe(Bench bench) {
        ItemStack axe = bench.item(Items.DIAMOND_AXE, CustomEnchantments.CLEAVING.key(), 2);
        axe.set(TemperComponents.PROGRESS, new UseProgress(Map.of(CustomEnchantments.CLEAVING.key(), 12)));
        return axe;
    }

    /** Two that exclude each other must never both work, whatever was done while one of them was switched off. */
    @GameTest
    public void whatIsSwitchedOffMakesWayForWhatItExcludes(GameTestHelper helper) {
        ResourceKey<Enchantment> cleaving = CustomEnchantments.CLEAVING.key();
        run(helper, bench -> {
            bench.player.setExperienceLevels(100);
            ItemStack enchanted = cleavingAxe(bench);
            ItemStack[] combined = new ItemStack[1];
            Bench.with(CustomEnchantments.CLEAVING.setting(), false, () -> {
                enchanted.enchant(bench.enchantment(Enchantments.SHARPNESS), 1);
                helper.setBlock(WORKPLACE, Blocks.ANVIL);
                combined[0] = bench.pickUp(WorkshopGameTests.anvil(bench, cleavingAxe(bench), bench.item(Items.DIAMOND_AXE, Enchantments.SHARPNESS, 1)), 2);
            });
            for (ItemStack axe : List.of(enchanted, combined[0])) {
                bench.equal(bench.level(axe, Enchantments.SHARPNESS), 1, "Sharpness, which came last");
                bench.equal(bench.level(axe, cleaving), 0, "Cleaving switched on again");
                bench.equal(bench.resting(axe, cleaving), 2, "Cleaving at rest");
                bench.equal(Bench.points(axe, cleaving), 12, "progress of Cleaving at rest");
            }

            ItemStack swapped = enchanted.copy();
            bench.isTrue(EnchantmentSwaps.activate(swapped, bench.enchantment(cleaving), helper.getLevel().registryAccess()), "a swap should bring it back");
            bench.equal(bench.level(swapped, cleaving), 2, "Cleaving after a swap");
            bench.equal(bench.resting(swapped, Enchantments.SHARPNESS), 1, "Sharpness after a swap");

            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, false, () -> {
                TemperTableMenu menu = WorkshopGameTests.openTable(bench, 20, true);
                menu.getSlot(0).set(enchanted);
                menu.getSlot(1).set(new ItemStack(Items.BOOK));
                menu.choose(bench.player, bench.enchantment(Enchantments.SHARPNESS));
                bench.equal(bench.level(menu.getSlot(0).getItem(), cleaving), 2, "Cleaving once Sharpness has left, without swapping");
                bench.equal(Bench.points(menu.getSlot(0).getItem(), cleaving), 12, "progress of Cleaving once Sharpness has left");
            });
        });
    }
}
