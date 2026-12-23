package com.thenathe.temper.gametest;

import com.thenathe.temper.TemperComponents;
import com.thenathe.temper.config.Settings;
import com.thenathe.temper.durability.MendingMode;
import com.thenathe.temper.history.HistoryKeeper;
import com.thenathe.temper.history.ItemHistory;
import com.thenathe.temper.repair.FieldRepairKit;
import com.thenathe.temper.repair.MendingFromMaterial;
import com.thenathe.temper.swapping.EnchantmentSwaps;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** What named items remember. */
public class HistoryGameTests {
    private static void run(GameTestHelper helper, Consumer<Bench> test) {
        try (Bench bench = new Bench(helper)) {
            test.accept(bench);
        }
        helper.succeed();
    }

    private static ItemStack named(Bench bench, ItemStack stack) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Old Friend"));
        return bench.hold(stack);
    }

    private static void mine(Bench bench, int blocks) {
        for (int i = 0; i < blocks; i++) {
            bench.helper.setBlock(new BlockPos(2, 2, 3), Blocks.STONE);
            bench.mine(new BlockPos(2, 2, 3));
        }
    }

    @GameTest
    public void blocksAndKillsAreWrittenInOneGo(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack pickaxe = named(bench, new ItemStack(Items.IRON_PICKAXE));
            mine(bench, 3);
            var cow = helper.spawn(EntityTypes.COW, new BlockPos(3, 1, 3));
            cow.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(bench.player), 1000);
            bench.isTrue(!pickaxe.has(TemperComponents.HISTORY), "nothing should be written while mining");
            HistoryKeeper.write(bench.player);
            bench.equal(ItemHistory.of(pickaxe), new ItemHistory(3, 1, 0, 0, ""), "the history");

            ItemStack plain = bench.hold(new ItemStack(Items.IRON_PICKAXE));
            mine(bench, 2);
            HistoryKeeper.write(bench.player);
            bench.isTrue(!plain.has(TemperComponents.HISTORY), "an item without a name should carry nothing");
            ItemStack off = named(bench, new ItemStack(Items.IRON_PICKAXE));
            Bench.with(Settings.ITEM_HISTORY, false, () -> mine(bench, 2));
            HistoryKeeper.write(bench.player);
            bench.isTrue(!off.has(TemperComponents.HISTORY), "nothing with the setting off");
        });
    }

    @GameTest
    public void aDroppedItemTakesItsHistoryAlong(GameTestHelper helper) {
        run(helper, bench -> {
            named(bench, new ItemStack(Items.IRON_PICKAXE));
            mine(bench, 2);
            bench.player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(
                    ServerboundPlayerActionPacket.Action.DROP_ITEM, BlockPos.ZERO, Direction.DOWN));
            bench.isTrue(bench.player.getMainHandItem().isEmpty(), "the pickaxe should be dropped");
            ItemStack dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(bench.player.blockPosition()).inflate(4)).stream()
                    .map(ItemEntity::getItem).filter(stack -> stack.is(Items.IRON_PICKAXE)).findFirst().orElse(ItemStack.EMPTY);
            bench.equal(ItemHistory.of(dropped).blocks(), 2, "blocks on the dropped pickaxe");
        });
    }

    @GameTest
    public void anvilsNameAndRepair(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.ANVIL);
        run(helper, bench -> {
            bench.player.setExperienceLevels(30);
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.setDamageValue(200);
            var menu = WorkshopGameTests.anvil(bench, sword, new ItemStack(Items.IRON_INGOT));
            menu.setItemName("Old Friend");
            ItemStack repaired = bench.pickUp(menu, 2);
            bench.equal(ItemHistory.of(repaired), new ItemHistory(0, 0, 1, 0, bench.player.getPlainTextName()), "after a name and a repair");
            menu = WorkshopGameTests.anvil(bench, repaired, ItemStack.EMPTY);
            menu.setItemName("New Friend");
            bench.equal(ItemHistory.of(bench.pickUp(menu, 2)).repairs(), 1, "repairs after only a new name");
        });
    }

    @GameTest
    public void everyRepairCounts(GameTestHelper helper) {
        run(helper, bench -> {
            bench.player.getInventory().setItem(20, new ItemStack(Items.IRON_INGOT, 9));
            ItemStack sword = named(bench, bench.item(Items.IRON_SWORD, Enchantments.MENDING, 1));
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(FieldRepairKit.ITEM));
            sword.setDamageValue(200);
            RepairGameTests.useKit(bench, bench.player.getOffhandItem(), InteractionHand.OFF_HAND);
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            bench.equal(ItemHistory.of(sword).repairs(), 1, "repairs after a kit");

            sword.setDamageValue(sword.getMaxDamage());
            Bench.with(values -> values.with(Settings.MENDING_FROM_MATERIAL, true).with(Settings.MENDING, MendingMode.KEEPS),
                    () -> MendingFromMaterial.repairEquipment(bench.player));
            bench.equal(ItemHistory.of(sword).repairs(), 2, "repairs after iron from the inventory");

            sword.setDamageValue(200);
            bench.player.giveExperiencePoints(50);
            Bench.with(Settings.MENDING, MendingMode.VANILLA, () -> {
                RepairGameTests.useSneaking(bench);
                RepairGameTests.useSneaking(bench);
            });
            bench.isTrue(sword.getDamageValue() < 200, "experience should repair it");
            bench.equal(ItemHistory.of(sword).repairs(), 3, "repairs after two uses in a row with experience");

            sword.setDamageValue(200);
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.GRINDSTONE);
            ItemStack merged = bench.pickUp(CurseCleanserGameTests.grindstone(bench, sword.copy(), new ItemStack(Items.IRON_SWORD)), 2);
            bench.equal(ItemHistory.of(merged).repairs(), 4, "repairs after a grindstone");
        });
    }

    @GameTest
    public void aSwapInTheInventoryKeepsWhatWasCounted(GameTestHelper helper) {
        run(helper, bench -> {
            ItemStack pickaxe = named(bench, bench.item(Items.IRON_PICKAXE, Enchantments.FORTUNE, 1));
            EnchantmentSwaps.rest(pickaxe, Enchantments.SILK_TOUCH, 1);
            mine(bench, 2);
            int slot = InventoryMenu.USE_ROW_SLOT_START + bench.player.getInventory().getSelectedSlot();
            Bench.with(Settings.SWAPPABLE_ENCHANTMENTS, true, () -> EnchantmentSwaps.request(
                    bench.player, bench.player.inventoryMenu.containerId, slot, bench.enchantment(Enchantments.SILK_TOUCH)));
            HistoryKeeper.write(bench.player);
            ItemStack swapped = bench.player.getMainHandItem();
            bench.equal(bench.level(swapped, Enchantments.SILK_TOUCH), 1, "Silk Touch after the swap");
            bench.equal(ItemHistory.of(swapped).blocks(), 2, "blocks after the swap");
        });
    }
}
