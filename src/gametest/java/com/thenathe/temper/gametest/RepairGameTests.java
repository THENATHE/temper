package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.leveling.UseProgress;
import com.thenathe.temper.repair.FieldRepairKit;
import com.thenathe.temper.repair.MendingFromMaterial;
import com.thenathe.temper.repair.PriorWork;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Anvil prices, mending the anvil itself, and the repairs that need no anvil. */
public class RepairGameTests {
    private static final BlockPos ANVIL = new BlockPos(2, 1, 3);

    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        helper.setBlock(ANVIL, Blocks.ANVIL);
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    private static boolean flattened() {
        return FabricLoader.getInstance().isModLoaded("taxfreelevels");
    }

    private static ItemStack sword(Bench bench, int repairCost, int sharpness) {
        ItemStack sword = bench.item(Items.IRON_SWORD, Enchantments.SHARPNESS, sharpness);
        sword.set(DataComponents.REPAIR_COST, repairCost);
        return sword;
    }

    /** What must not change when an item is repaired: everything but its damage. */
    private static void sameButDamage(Bench bench, ItemStack actual, ItemStack before, String what) {
        ItemStack expected = before.copy();
        expected.setDamageValue(actual.getDamageValue());
        expected.copyFrom(TemperComponents.HISTORY, actual);
        bench.isTrue(ItemStack.matches(actual, expected), what + " should be the same but for its damage: " + actual.getComponentsPatch());
    }

    @GameTest
    public void noPriceIsTooHigh(GameTestHelper helper) {
        run(helper, bench -> {
            bench.player.setExperienceLevels(100);
            AnvilMenu menu = WorkshopGameTests.anvil(bench, sword(bench, 31, 3), sword(bench, 15, 2));
            int price = menu.getCost();
            bench.isTrue(price > 46, "the price should be above 46, is " + price);
            bench.equal(((PriorWork) menu).temper$priorWork(), 46, "the part for prior work");
            Bench.with(Settings.TOO_EXPENSIVE, true, () -> {
                AnvilMenu limited = WorkshopGameTests.anvil(bench, sword(bench, 31, 3), sword(bench, 15, 2));
                if (!flattened()) {
                    bench.isTrue(limited.getSlot(2).getItem().isEmpty(), "with the limit on it should be refused");
                }
            });
            menu = WorkshopGameTests.anvil(bench, sword(bench, 31, 3), sword(bench, 15, 2));
            bench.player.setExperienceLevels(price - 1);
            bench.isTrue(bench.pickUp(menu, 2).isEmpty(), "one level short should not be enough");
            bench.player.setExperienceLevels(price);
            ItemStack taken = bench.pickUp(menu, 2);
            bench.equal(bench.level(taken, Enchantments.SHARPNESS), 3, "Sharpness");
            if (!flattened()) {
                bench.equal(bench.player.experienceLevel, 0, "levels left");
            }

            AnvilMenu worn = WorkshopGameTests.anvil(bench, sword(bench, Integer.MAX_VALUE, 3), sword(bench, 0, 2));
            bench.equal(worn.getCost(), (int) Short.MAX_VALUE, "the highest price that can be shown");
        });
    }

    @GameTest
    public void priorWorkIsOnlyNamedWhereItCosts(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack damaged = sword(bench, 7, 1);
            damaged.setDamageValue(100);
            bench.equal(((PriorWork) WorkshopGameTests.anvil(bench, damaged, new ItemStack(Items.IRON_INGOT))).temper$priorWork(), 0, "for a free repair");
            bench.equal(((PriorWork) WorkshopGameTests.anvil(bench, sword(bench, 7, 1), ScrapResetGameTests.scrap(1))).temper$priorWork(), 0, "for scrap");
            Bench.with(Settings.PRICE_BY_RESULT, true, () -> bench.equal(
                    ((PriorWork) WorkshopGameTests.anvil(bench, sword(bench, 7, 1), sword(bench, 7, 1))).temper$priorWork(), 0, "priced by the result"));
        });
    }

    @GameTest
    public void oneBookNeverEnchantsAStack(GameTestHelper helper) {
        run(helper, bench -> Bench.with(values -> values.with(Settings.PRICE_BY_RESULT, true).with(Settings.ANVILS_REFUSE_BOOKS, false), () -> {
            bench.player.setExperienceLevels(100);
            ItemStack book = EnchantmentHelper.createBook(new EnchantmentInstance(bench.enchantment(Enchantments.VANISHING_CURSE), 1));
            AnvilMenu one = WorkshopGameTests.anvil(bench, new ItemStack(Items.COMPASS), book.copy());
            bench.isTrue(one.getSlot(AnvilMenu.RESULT_SLOT).hasItem(), "a single compass should take the book");
            for (boolean limited : new boolean[] {false, true}) {
                Bench.with(Settings.TOO_EXPENSIVE, limited, () -> {
                    AnvilMenu stack = WorkshopGameTests.anvil(bench, new ItemStack(Items.COMPASS, 16), book.copy());
                    bench.isTrue(!stack.getSlot(AnvilMenu.RESULT_SLOT).hasItem(), "a stack should be refused, with the limit " + limited);
                });
            }
        }));
    }

    @GameTest
    public void aBookThatAddsNothingIsRefused(GameTestHelper helper) {
        run(helper, bench -> Bench.with(Settings.ANVILS_REFUSE_BOOKS, false, () -> {
            bench.player.setExperienceLevels(100);
            ItemStack book = bench.item(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 3);
            AnvilMenu same = WorkshopGameTests.anvil(bench, sword(bench, 0, 3), book.copy());
            bench.isTrue(!same.getSlot(AnvilMenu.RESULT_SLOT).hasItem(), "a book of the level the sword has should be refused");
            same.setItemName("Blade");
            bench.isTrue(same.getSlot(AnvilMenu.RESULT_SLOT).hasItem(), "a new name is still a change");
            AnvilMenu lower = WorkshopGameTests.anvil(bench, sword(bench, 0, 4), book.copy());
            bench.isTrue(!lower.getSlot(AnvilMenu.RESULT_SLOT).hasItem(), "a book of a lower level should be refused");
            ItemStack raised = WorkshopGameTests.anvil(bench, sword(bench, 0, 2), book.copy()).getSlot(AnvilMenu.RESULT_SLOT).getItem();
            bench.equal(bench.level(raised, Enchantments.SHARPNESS), 3, "a book of a higher level should go on");
        }));
    }

    @GameTest
    public void thePriceCanGoByTheResult(GameTestHelper helper) {
        run(helper, bench -> Bench.with(values -> values.with(Settings.PRICE_BY_RESULT, true).with(Settings.SWAPPABLE_ENCHANTMENTS, true), () -> {
            bench.player.setExperienceLevels(100);
            int sharpness = bench.enchantment(Enchantments.SHARPNESS).value().getAnvilCost();
            int smite = bench.enchantment(Enchantments.SMITE).value().getAnvilCost();
            int looting = bench.enchantment(Enchantments.LOOTING).value().getAnvilCost();
            ItemStack first = sword(bench, 63, 3);
            ItemStack second = bench.item(Items.IRON_SWORD, Enchantments.SMITE, 2, Enchantments.LOOTING, 2);
            second.set(DataComponents.REPAIR_COST, 31);
            for (boolean limited : new boolean[] {false, true}) {
                Bench.with(Settings.TOO_EXPENSIVE, limited, () -> {
                    AnvilMenu menu = WorkshopGameTests.anvil(bench, first.copy(), second.copy());
                    bench.equal(menu.getCost(), 3 * sharpness + 2 * smite + 2 * looting, "price, with the limit " + limited);
                    ItemStack result = bench.pickUp(menu, 2);
                    bench.equal(bench.resting(result, Enchantments.SMITE), 2, "Smite at rest");
                    bench.equal(result.get(DataComponents.REPAIR_COST), 63, "the repair cost should stay");
                });
            }
            AnvilMenu plain = WorkshopGameTests.anvil(bench, damaged(Items.IRON_SWORD, 200), damaged(Items.IRON_SWORD, 100));
            bench.equal(plain.getCost(), 1, "price of two plain swords");
            Bench.with(Settings.FREE_RENAMES, false, () -> {
                AnvilMenu renaming = WorkshopGameTests.anvil(bench, first.copy(), ItemStack.EMPTY);
                renaming.setItemName("Blade");
                bench.equal(renaming.getCost(), 1, "price of a name");
            });
        }));
    }

    private static ItemStack damaged(Item item, int damage) {
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue(damage);
        return stack;
    }

    private static InteractionResult useOnAnvil(Bench bench) {
        BlockPos pos = bench.helper.absolutePos(ANVIL);
        return bench.player.gameMode.useItemOn(bench.player, bench.helper.getLevel(), bench.player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    @GameTest
    public void ironMendsTheAnvilItself(GameTestHelper helper) {
        run(helper, bench -> {
            helper.setBlock(ANVIL, Blocks.DAMAGED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.WEST));
            ItemStack iron = bench.hold(new ItemStack(Items.IRON_INGOT, 5));
            useOnAnvil(bench);
            bench.isTrue(bench.player.containerMenu instanceof AnvilMenu, "a damaged anvil should open for someone who isn't sneaking");
            helper.assertBlockPresent(Blocks.DAMAGED_ANVIL, ANVIL);
            bench.player.closeContainer();
            bench.player.setShiftKeyDown(true);
            Bench.with(Settings.ANVIL_BLOCK_REPAIR, false, () -> {
                useOnAnvil(bench);
                helper.assertBlockPresent(Blocks.DAMAGED_ANVIL, ANVIL);
            });
            useOnAnvil(bench);
            helper.assertBlockPresent(Blocks.CHIPPED_ANVIL, ANVIL);
            useOnAnvil(bench);
            helper.assertBlockPresent(Blocks.ANVIL, ANVIL);
            bench.equal(helper.getBlockState(ANVIL).getValue(AnvilBlock.FACING), Direction.WEST, "which way it faces");
            bench.equal(iron.getCount(), 3, "iron left");
            bench.player.setShiftKeyDown(false);
            useOnAnvil(bench);
            bench.isTrue(bench.player.containerMenu instanceof AnvilMenu, "a whole anvil should open");
            bench.equal(iron.getCount(), 3, "iron left after opening it");
        });
    }

    private static InteractionResult useKit(Bench bench, InteractionHand hand) {
        return useKit(bench, bench.player.getItemInHand(hand), hand);
    }

    static InteractionResult useKit(Bench bench, ItemStack kit, InteractionHand hand) {
        bench.player.getCooldowns().removeCooldown(bench.player.getCooldowns().getCooldownGroup(kit));
        return bench.player.gameMode.useItem(bench.player, bench.helper.getLevel(), kit, hand);
    }

    @GameTest
    public void theKitRepairsHalfAsWell(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack sword = CurseCleanserGameTests.storiedSword(bench);
            sword.setDamageValue(sword.getMaxDamage());
            ItemStack before = sword.copy();
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, sword);
            ItemStack kit = bench.hold(new ItemStack(FieldRepairKit.ITEM));
            useKit(bench, InteractionHand.MAIN_HAND);
            bench.equal(sword.getDamageValue(), sword.getMaxDamage(), "damage without material");
            bench.player.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 3));
            Bench.with(Settings.FIELD_REPAIR_KIT, false, () -> useKit(bench, InteractionHand.MAIN_HAND));
            bench.equal(sword.getDamageValue(), sword.getMaxDamage(), "damage with the kit turned off");

            useKit(bench, InteractionHand.MAIN_HAND);
            bench.equal(sword.getDamageValue(), sword.getMaxDamage() - sword.getMaxDamage() / 2, "damage after one diamond");
            bench.equal(kit.getDamageValue(), 1, "wear on the kit");
            sameButDamage(bench, sword, before, "the sword");
            useKit(bench, InteractionHand.MAIN_HAND);
            useKit(bench, InteractionHand.MAIN_HAND);
            bench.equal(sword.getDamageValue(), 0, "damage after three diamonds");
            useKit(bench, InteractionHand.MAIN_HAND);
            bench.equal(CurseCleanserGameTests.count(bench, Items.DIAMOND), 0, "diamonds left");
            bench.equal(kit.getDamageValue(), 3, "wear on the kit once there is nothing to repair");

            ItemStack pickaxe = bench.hold(damaged(Items.IRON_PICKAXE, 250));
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, kit);
            bench.player.getInventory().setItem(20, new ItemStack(Items.IRON_INGOT));
            useKit(bench, InteractionHand.OFF_HAND);
            bench.equal(pickaxe.getDamageValue(), 125, "damage of a pickaxe in the main hand");
        });
    }

    @GameTest
    public void mendingUsesCarriedMaterial(GameTestHelper helper) {
        run(helper, bench -> Bench.with(values -> values.with(Settings.MENDING_FROM_MATERIAL, true).with(Settings.MENDING, MendingMode.KEEPS), () -> {
            ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.MENDING, 1, Enchantments.PROTECTION, 2);
            chestplate.set(TemperComponents.PROGRESS, new UseProgress(Map.of(Enchantments.PROTECTION, 9)));
            ItemStack before = chestplate.copy();
            int share = Math.ceilDiv(chestplate.getMaxDamage(), 3);
            bench.player.setItemSlot(EquipmentSlot.CHEST, chestplate);
            ItemStack diamonds = new ItemStack(Items.DIAMOND, 5);
            bench.player.getInventory().setItem(20, diamonds);
            chestplate.setDamageValue(share - 1);
            MendingFromMaterial.repairEquipment(bench.player);
            bench.equal(diamonds.getCount(), 5, "diamonds before a whole one is due");
            chestplate.setDamageValue(share + 4);
            MendingFromMaterial.repairEquipment(bench.player);
            bench.equal(chestplate.getDamageValue(), 4, "damage after one diamond");
            bench.equal(diamonds.getCount(), 4, "diamonds after one is due");
            sameButDamage(bench, chestplate, before, "the chestplate");

            ItemStack without = bench.hold(damaged(Items.DIAMOND_PICKAXE, 1561));
            MendingFromMaterial.repairEquipment(bench.player);
            bench.equal(without.getDamageValue(), 1561, "a pickaxe without Mending");
            ItemStack broken = bench.hold(bench.item(Items.DIAMOND_PICKAXE, Enchantments.MENDING, 1));
            broken.setDamageValue(broken.getMaxDamage());
            Bench.with(Settings.MENDING, MendingMode.OFF, () -> MendingFromMaterial.repairEquipment(bench.player));
            bench.equal(broken.getDamageValue(), broken.getMaxDamage(), "a broken pickaxe with Mending off");
            MendingFromMaterial.repairEquipment(bench.player);
            bench.equal(broken.getDamageValue(), 0, "a broken pickaxe");
            bench.equal(diamonds.getCount(), 3, "diamonds after the pickaxe");
        }));
    }

    @GameTest
    public void materialComesBeforeBreaking(GameTestHelper helper) {
        run(helper, bench -> Bench.with(values -> values.with(Settings.MENDING_FROM_MATERIAL, true).with(Settings.MENDING, MendingMode.VANILLA), () -> {
            ItemStack iron = new ItemStack(Items.IRON_INGOT, 1);
            bench.player.getInventory().setItem(20, iron);
            ItemStack sword = bench.hold(bench.item(Items.IRON_SWORD, Enchantments.MENDING, 1));
            sword.setDamageValue(sword.getMaxDamage() - 1);
            sword.hurtAndBreak(1, bench.player, InteractionHand.MAIN_HAND);
            bench.isTrue(!sword.isEmpty() && sword.getDamageValue() == 0, "the sword should be whole: " + sword.getDamageValue());
            bench.isTrue(iron.isEmpty(), "the iron should be used");
            sword.setDamageValue(sword.getMaxDamage() - 1);
            sword.hurtAndBreak(1, bench.player, InteractionHand.MAIN_HAND);
            bench.isTrue(sword.isEmpty(), "without iron it should break as usual");
        }));
    }

    @GameTest
    public void mendingGrowsFromTheseRepairs(GameTestHelper helper) {
        run(helper, bench -> Bench.with(values -> values.with(Settings.MENDING_FROM_MATERIAL, true).with(Settings.MENDING, MendingMode.GROWS), () -> {
            ItemStack chestplate = bench.item(Items.DIAMOND_CHESTPLATE, Enchantments.MENDING, 1);
            int share = Math.ceilDiv(chestplate.getMaxDamage(), 3);
            chestplate.setDamageValue(share);
            bench.player.setItemSlot(EquipmentSlot.CHEST, chestplate);
            bench.player.getInventory().setItem(20, new ItemStack(Items.DIAMOND));
            MendingFromMaterial.repairEquipment(bench.player);
            // In a world that wasn't loaded in this mode Mending has no second level to grow to, and so holds no points.
            boolean grows = bench.enchantment(Enchantments.MENDING).value().getMaxLevel() == MendingMode.GROWN_LEVEL;
            bench.equal(Bench.points(chestplate, Enchantments.MENDING), grows ? share : 0, "progress of Mending");
        }));
    }

    static InteractionResult useSneaking(Bench bench) {
        bench.player.setShiftKeyDown(true);
        InteractionResult result = bench.player.gameMode.useItem(bench.player, bench.helper.getLevel(), bench.player.getMainHandItem(), InteractionHand.MAIN_HAND);
        bench.player.setShiftKeyDown(false);
        return result;
    }

    @GameTest
    public void sneakingAndUsingSpendsExperience(GameTestHelper helper) {
        run(helper, bench -> Bench.with(Settings.MENDING, MendingMode.VANILLA, () -> {
            bench.player.giveExperiencePoints(50);
            ItemStack sword = bench.hold(bench.item(Items.DIAMOND_SWORD, Enchantments.MENDING, 1, Enchantments.SHARPNESS, 2));
            sword.setDamageValue(60);
            ItemStack before = sword.copy();
            Bench.with(Settings.CLICK_TO_MEND, false, () -> useSneaking(bench));
            Bench.with(Settings.MENDING, MendingMode.KEEPS, () -> useSneaking(bench));
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TORCH));
            useSneaking(bench);
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            bench.player.gameMode.useItem(bench.player, helper.getLevel(), sword, InteractionHand.MAIN_HAND);
            bench.equal(sword.getDamageValue(), 60, "damage while it shouldn't work");
            bench.equal(bench.player.totalExperience, 50, "experience while it shouldn't work");

            useSneaking(bench);
            bench.equal(sword.getDamageValue(), 20, "damage after one use");
            bench.equal(bench.player.totalExperience, 30, "experience after one use");
            useSneaking(bench);
            bench.equal(sword.getDamageValue(), 0, "damage after two");
            bench.equal(bench.player.totalExperience, 20, "experience after two, the second of which needed half");
            useSneaking(bench);
            bench.equal(bench.player.totalExperience, 20, "experience with nothing to repair");
            sameButDamage(bench, sword, before, "the sword");

            sword.setDamageValue(sword.getMaxDamage());
            useSneaking(bench);
            bench.equal(sword.getDamageValue(), sword.getMaxDamage() - 40, "a broken sword");
            bench.equal(bench.player.experienceLevel, 0, "levels left");
            useSneaking(bench);
            bench.equal(sword.getDamageValue(), sword.getMaxDamage() - 40, "a broken sword without experience");

            bench.player.giveExperiencePoints(100);
            for (ItemStack stack : List.of(new ItemStack(Items.SHIELD), new ItemStack(Items.FISHING_ROD))) {
                stack.enchant(bench.enchantment(Enchantments.MENDING), 1);
                stack.setDamageValue(30);
                bench.hold(stack);
                useSneaking(bench);
                bench.player.stopUsingItem();
                bench.isTrue(stack.getDamageValue() >= 30 && bench.player.totalExperience == 100, stack + " should do what it always does");
            }
        }));
    }
}
